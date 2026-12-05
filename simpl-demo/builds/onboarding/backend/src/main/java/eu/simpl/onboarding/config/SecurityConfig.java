package eu.simpl.onboarding.config;

import eu.simpl.onboarding.logging.BusinessLog;
import eu.simpl.onboarding.web.Caller;
import eu.simpl.onboarding.web.ProblemType;
import eu.simpl.onboarding.web.ProblemWriter;
import eu.simpl.onboarding.web.Route;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Duration;
import java.util.List;
import java.util.function.Supplier;
import org.springframework.boot.restclient.RestTemplateBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.authorization.AuthorizationResult;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

/**
 * Token validation and the role check (D5 steps 1 and 2, D26, OWT-A07): signature from the realm JWKS, issuer,
 * audience and expiry on every call; only end-user tokens; roles per operation from the route table.
 */
@Configuration
public class SecurityConfig {

    /** The management port (E5) serves health and metrics without a token; it is not exposed to clients. */
    @Bean
    @org.springframework.core.annotation.Order(1)
    SecurityFilterChain management(
            HttpSecurity http,
            @org.springframework.beans.factory.annotation.Value("${management.server.port:8081}") int port)
            throws Exception {
        http.securityMatcher(request -> request.getLocalPort() == port)
                .csrf(c -> c.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(a -> a.anyRequest().permitAll());
        return http.build();
    }

    @Bean
    @org.springframework.core.annotation.Order(2)
    SecurityFilterChain api(HttpSecurity http, OnboardingProperties props, BusinessLog businessLog, JwtDecoder decoder)
            throws Exception {
        http.csrf(c -> c.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .requestCache(c -> c.disable())
                .headers(h -> h.cacheControl(c -> c.disable()).frameOptions(f -> f.deny()))
                .cors(c -> c.configurationSource(cors(props)))
                .authorizeHttpRequests(a -> a.anyRequest().access(new RouteAuthorization()))
                .oauth2ResourceServer(o -> o.jwt(j -> j.decoder(decoder))
                        .authenticationEntryPoint((req, res, ex) -> {
                            businessLog.accessDenied(null, 401, req.getMethod(), req.getRequestURI());
                            ProblemWriter.write(
                                    res, ProblemType.AUTHENTICATION_REQUIRED, "A valid bearer token is required");
                        })
                        .accessDeniedHandler((req, res, ex) -> {
                            businessLog.accessDenied(username(), 403, req.getMethod(), req.getRequestURI());
                            ProblemWriter.write(
                                    res,
                                    ProblemType.ACCESS_DENIED,
                                    "The caller has no role that allows this operation");
                        }))
                .exceptionHandling(e -> e.authenticationEntryPoint((req, res, ex) -> {
                    businessLog.accessDenied(null, 401, req.getMethod(), req.getRequestURI());
                    ProblemWriter.write(res, ProblemType.AUTHENTICATION_REQUIRED, "A valid bearer token is required");
                }));
        return http.build();
    }

    private static String username() {
        var auth = org.springframework.security.core.context.SecurityContextHolder.getContext()
                .getAuthentication();
        return auth instanceof JwtAuthenticationToken t ? t.getToken().getClaimAsString("preferred_username") : null;
    }

    private static UrlBasedCorsConfigurationSource cors(OnboardingProperties props) {
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        List<String> origins = props.corsAllowedOrigins() == null
                ? List.of()
                : props.corsAllowedOrigins().stream().filter(o -> !o.isBlank()).toList();
        if (!origins.isEmpty()) {
            CorsConfiguration cfg = new CorsConfiguration();
            cfg.setAllowedOrigins(origins);
            cfg.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE"));
            cfg.setAllowedHeaders(List.of("Authorization", "Content-Type", "Accept", "traceparent"));
            cfg.setMaxAge(600L);
            source.registerCorsConfiguration("/**", cfg);
        }
        return source;
    }

    @Bean
    JwtDecoder jwtDecoder(OnboardingProperties props, RestTemplateBuilder builder) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withJwkSetUri(props.jwkSetUri())
                .restOperations(builder.connectTimeout(Duration.ofSeconds(2))
                        .readTimeout(Duration.ofSeconds(5))
                        .build())
                .build();
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefaultWithIssuer(props.tokenIssuer()),
                audienceValidator(props.tokenAudiences()),
                endUserValidator()));
        return decoder;
    }

    static OAuth2TokenValidator<Jwt> audienceValidator(List<String> audiences) {
        return jwt -> jwt.getAudience() != null && jwt.getAudience().stream().anyMatch(audiences::contains)
                ? OAuth2TokenValidatorResult.success()
                : OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", "Wrong audience", null));
    }

    /** Only end-user tokens: client credentials (service account) tokens are refused (D26). */
    static OAuth2TokenValidator<Jwt> endUserValidator() {
        return jwt -> {
            String username = jwt.getClaimAsString("preferred_username");
            boolean serviceAccount = jwt.hasClaim("client_id")
                    || jwt.hasClaim("clientId")
                    || (username != null && username.startsWith("service-account-"));
            return serviceAccount || jwt.getSubject() == null
                    ? OAuth2TokenValidatorResult.failure(
                            new OAuth2Error("invalid_token", "Not an end-user token", null))
                    : OAuth2TokenValidatorResult.success();
        };
    }

    /** Grants a call when the token is valid and the caller holds a role of the matched route (D26). */
    static final class RouteAuthorization implements AuthorizationManager<RequestAuthorizationContext> {

        @Override
        public AuthorizationResult authorize(Supplier<? extends Authentication> auth, RequestAuthorizationContext ctx) {
            HttpServletRequest request = ctx.getRequest();
            Authentication authentication = auth.get();
            if (request.getDispatcherType() == jakarta.servlet.DispatcherType.ERROR) {
                return new AuthorizationDecision(true);
            }
            if ("OPTIONS".equals(request.getMethod()) && request.getAttribute(Route.ATTRIBUTE) == null) {
                return new AuthorizationDecision(true);
            }
            if (!(authentication instanceof JwtAuthenticationToken token)) {
                return new AuthorizationDecision(false);
            }
            Route route = (Route) request.getAttribute(Route.ATTRIBUTE);
            if (route == null || !route.built()) {
                return new AuthorizationDecision(route != null);
            }
            return new AuthorizationDecision(
                    route.access().permits(Caller.from(token.getToken()).simplRoles()));
        }
    }
}
