package eu.simpl.onboarding.config;

import eu.simpl.onboarding.service.BusinessLog;
import eu.simpl.onboarding.web.ApiRoutes;
import eu.simpl.onboarding.web.ApiRoutes.Route;
import eu.simpl.onboarding.web.Caller;
import eu.simpl.onboarding.web.ProblemType;
import eu.simpl.onboarding.web.ProblemWriter;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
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
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.security.web.firewall.RequestRejectedHandler;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

/**
 * Authentication and authorisation (D5 steps 1 and 2, D26, E2): every call needs a valid Keycloak bearer token
 * (signature from the realm JWKS, issuer, audience, expiry); roles come from realm_access.roles; the role table is
 * {@link ApiRoutes}. Client-credentials (service account) tokens are refused.
 */
@Configuration
public class SecurityConfig {

    private static final java.util.Set<String> STANDARD_METHODS =
            java.util.Set.of("GET", "HEAD", "POST", "PUT", "PATCH", "DELETE", "OPTIONS", "TRACE");

    /** The management port (E5) serves health and metrics without a token; it is not exposed outside the stack. */
    @Bean
    @org.springframework.core.annotation.Order(0)
    SecurityFilterChain management(HttpSecurity http,
                                   @org.springframework.beans.factory.annotation.Value("${management.server.port}")
                                   int managementPort) throws Exception {
        http.securityMatcher(request -> request.getLocalPort() == managementPort)
                .csrf(c -> c.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(a -> a.anyRequest().permitAll());
        return http.build();
    }

    @Bean
    @org.springframework.core.annotation.Order(1)
    SecurityFilterChain api(HttpSecurity http, JwtDecoder decoder, ProblemWriter problems, BusinessLog log,
                            OnboardingProperties props) throws Exception {
        AuthenticationEntryPoint entryPoint = (request, response, ex) -> {
            log.event(BusinessLog.ACCESS_DENIED, null).put("status", 401)
                    .put("operation", operation(request)).log();
            response.setHeader("WWW-Authenticate", "Bearer");
            problems.write(response, ProblemType.AUTHENTICATION_REQUIRED,
                    "A valid bearer token is required");
        };
        AccessDeniedHandler denied = (request, response, ex) -> {
            log.event(BusinessLog.ACCESS_DENIED, username()).put("status", 403)
                    .put("operation", operation(request)).log();
            problems.write(response, ProblemType.ACCESS_DENIED, "The caller has no role for this operation");
        };
        http.csrf(c -> c.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .requestCache(c -> c.disable())
                .anonymous(a -> { })
                .cors(c -> c.configurationSource(cors(props)))
                .headers(h -> h.cacheControl(c -> c.disable()).contentTypeOptions(c -> c.disable()))
                .authorizeHttpRequests(a -> a
                        .dispatcherTypeMatchers(jakarta.servlet.DispatcherType.ERROR).permitAll()
                        .anyRequest().access(new RouteAuthorization()))
                .exceptionHandling(e -> e.authenticationEntryPoint(entryPoint).accessDeniedHandler(denied))
                .oauth2ResourceServer(o -> o.jwt(j -> j.decoder(decoder))
                        .authenticationEntryPoint(entryPoint).accessDeniedHandler(denied));
        return http.build();
    }

    @Bean
    RequestRejectedHandler requestRejectedHandler(ProblemWriter problems) {
        return (request, response, ex) -> {
            // The firewall refuses methods outside the standard set (for example QUERY) before the route table runs;
            // on a known path that is still "method not allowed" (405), not a bad URL.
            String path = request.getRequestURI().substring(request.getContextPath().length());
            if (!STANDARD_METHODS.contains(request.getMethod()) && ApiRoutes.pathKnown(path)) {
                response.setHeader("Allow", String.join(", ", ApiRoutes.allowed(path)));
                problems.write(response, ProblemType.METHOD_NOT_ALLOWED,
                        "Method " + request.getMethod() + " is not allowed on this path");
                return;
            }
            // A URL the firewall refuses (control characters, path tricks): 404 when it names no built operation,
            // else 400, so the answer is always one the operation documents.
            var route = ApiRoutes.find(request.getMethod(), path);
            if (route.isEmpty() || route.get().access() == ApiRoutes.Access.NOT_BUILT) {
                problems.write(response, ProblemType.RESOURCE_NOT_FOUND, "No resource exists at this path");
                return;
            }
            problems.write(response, ProblemType.INVALID_INPUT, "The request URL is not acceptable");
        };
    }

    @Bean
    JwtDecoder jwtDecoder(OnboardingProperties props) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(2));
        factory.setReadTimeout(Duration.ofSeconds(5));
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withJwkSetUri(props.jwt().jwkSetUri())
                .restOperations(new RestTemplate(factory)).build();
        OAuth2TokenValidator<Jwt> validator = new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefaultWithIssuer(props.jwt().issuer()),
                audienceValidator(props.jwt().audienceList()),
                SecurityConfig::endUserOnly);
        decoder.setJwtValidator(validator);
        return decoder;
    }

    static OAuth2TokenValidator<Jwt> audienceValidator(List<String> audiences) {
        return jwt -> {
            List<String> aud = jwt.getAudience();
            boolean ok = aud != null && aud.stream().anyMatch(audiences::contains);
            return ok ? OAuth2TokenValidatorResult.success()
                    : OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", "audience", null));
        };
    }

    /** Only end-user tokens: service-account (client credentials) tokens are not accepted (D26). */
    static OAuth2TokenValidatorResult endUserOnly(Jwt jwt) {
        String username = jwt.getClaimAsString("preferred_username");
        boolean serviceAccount = username != null && username.startsWith("service-account-");
        if (serviceAccount || jwt.getSubject() == null) {
            return OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", "end user token", null));
        }
        return OAuth2TokenValidatorResult.success();
    }

    private UrlBasedCorsConfigurationSource cors(OnboardingProperties props) {
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        List<String> origins = props.corsOrigins();
        if (!origins.isEmpty()) {
            CorsConfiguration config = new CorsConfiguration();
            config.setAllowedOrigins(origins);
            config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE"));
            config.setAllowedHeaders(List.of("Authorization", "Content-Type", "Accept", "traceparent"));
            config.setMaxAge(600L);
            source.registerCorsConfiguration("/**", config);
        }
        return source;
    }

    private static String operation(HttpServletRequest request) {
        return ApiRoutes.find(request.getMethod(), path(request)).map(Route::operationId).orElse(null);
    }

    static String path(HttpServletRequest request) {
        String uri = request.getRequestURI();
        String ctx = request.getContextPath();
        return ctx != null && !ctx.isEmpty() && uri.startsWith(ctx) ? uri.substring(ctx.length()) : uri;
    }

    private static String username() {
        var auth = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        if (auth instanceof JwtAuthenticationToken token) {
            return Optional.ofNullable(token.getToken().getClaimAsString("preferred_username")).orElse("unknown");
        }
        return null;
    }

    /** D5 step 2: the caller must hold one of the operation's roles (route table). */
    static final class RouteAuthorization implements AuthorizationManager<RequestAuthorizationContext> {

        @Override
        public AuthorizationResult authorize(Supplier<? extends Authentication> authentication,
                                             RequestAuthorizationContext context) {
            Authentication auth = authentication.get();
            if (!(auth instanceof JwtAuthenticationToken token) || !auth.isAuthenticated()) {
                return new AuthorizationDecision(false);
            }
            HttpServletRequest request = context.getRequest();
            Optional<Route> route = ApiRoutes.find(request.getMethod(), path(request));
            if (route.isEmpty()) {
                // Unknown path or undeclared method: 404 or 405 later (D62), for any authenticated caller.
                return new AuthorizationDecision(true);
            }
            return new AuthorizationDecision(allowed(route.get(), Caller.rolesOf(token.getToken())));
        }

        static boolean allowed(Route route, Set<String> roles) {
            return switch (route.access()) {
                case AUTHENTICATED, NOT_BUILT -> true;
                case ROLES -> route.roles().stream().anyMatch(roles::contains);
                case CREATE_REQUEST -> {
                    Set<String> simpl = Caller.simplRoles(roles);
                    yield simpl.isEmpty() || simpl.equals(Set.of(Caller.APPLICANT));
                }
            };
        }
    }
}
