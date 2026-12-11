package eu.europa.ec.simpl.offboarding.config;

import eu.europa.ec.simpl.offboarding.domain.ProblemType;
import eu.europa.ec.simpl.offboarding.web.ProblemWriter;
import eu.europa.ec.simpl.offboarding.web.RequestGuardFilter;
import jakarta.servlet.DispatcherType;
import java.time.Duration;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtIssuerValidator;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.firewall.HttpFirewall;
import org.springframework.security.web.firewall.RequestRejectedHandler;
import org.springframework.security.web.firewall.StrictHttpFirewall;
import org.springframework.security.web.savedrequest.NullRequestCache;
import org.springframework.security.web.util.matcher.RequestMatcher;

/**
 * The service validates every token itself (D26 style, ARCH-31): signature, issuer 'simpl', audience offboarding-be,
 * expiry without clock skew (D122). IATTR_M as a realm role or a client role of offboarding-be (D154).
 */
@Configuration(proxyBeanMethods = false)
public class SecurityConfig {
    static final String ROLE = "IATTR_M";
    static final String CLIENT = "offboarding-be";

    @Bean
    JwtDecoder jwtDecoder(
            @Value("${offboarding.jwt.jwk-set-uri}") String jwkSetUri,
            @Value("${offboarding.jwt.issuer}") String issuer,
            @Value("${offboarding.jwt.audience}") String audience) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withJwkSetUri(jwkSetUri).build();
        OAuth2TokenValidator<Jwt> audienceValidator =
                new JwtClaimValidator<Collection<String>>("aud", aud -> aud != null && aud.contains(audience));
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                new JwtTimestampValidator(Duration.ZERO),
                new JwtIssuerValidator(issuer),
                audienceValidator,
                new JwtClaimValidator<String>("sub", sub -> sub != null && !sub.isBlank())));
        return decoder;
    }

    @Bean
    @Order(1)
    SecurityFilterChain management(HttpSecurity http, @Value("${offboarding.management-port}") int port)
            throws Exception {
        RequestMatcher onManagementPort = request -> request.getLocalPort() == port;
        http.securityMatcher(onManagementPort)
                .authorizeHttpRequests(a -> a.anyRequest().permitAll())
                .csrf(c -> c.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS));
        return http.build();
    }

    @Bean
    @Order(2)
    SecurityFilterChain api(HttpSecurity http, ProblemWriter problems) throws Exception {
        http.authorizeHttpRequests(a -> a.dispatcherTypeMatchers(DispatcherType.ERROR)
                        .permitAll()
                        .requestMatchers(r -> "GET".equals(r.getMethod())
                                && RequestGuardFilter.OPENAPI_PATH.equals(r.getRequestURI()))
                        .permitAll()
                        .anyRequest()
                        .access(operatorRole()))
                .oauth2ResourceServer(o -> o.jwt(j -> {})
                        .authenticationEntryPoint((req, res, e) -> problems.write(
                                req, res, ProblemType.AUTHENTICATION_REQUIRED, "A valid bearer token is required"))
                        .accessDeniedHandler((req, res, e) ->
                                problems.write(req, res, ProblemType.ACCESS_DENIED, "Operation not permitted")))
                .exceptionHandling(e -> e.authenticationEntryPoint((req, res, ex) -> problems.write(
                                req, res, ProblemType.AUTHENTICATION_REQUIRED, "A valid bearer token is required"))
                        .accessDeniedHandler((req, res, ex) ->
                                problems.write(req, res, ProblemType.ACCESS_DENIED, "Operation not permitted")))
                .requestCache(c -> c.requestCache(new NullRequestCache()))
                .csrf(c -> c.disable())
                .anonymous(a -> {})
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS));
        return http.build();
    }

    /** Any method reaches the request rules, so TRACE and unknown methods get 405 with Allow (D153). */
    @Bean
    HttpFirewall httpFirewall() {
        StrictHttpFirewall firewall = new StrictHttpFirewall();
        firewall.setUnsafeAllowAnyHttpMethod(true);
        return firewall;
    }

    @Bean
    RequestRejectedHandler requestRejectedHandler(ProblemWriter problems) {
        return (req, res, e) -> problems.write(req, res, ProblemType.INVALID_INPUT, "The request cannot be read");
    }

    static AuthorizationManager<org.springframework.security.web.access.intercept.RequestAuthorizationContext>
            operatorRole() {
        return (authentication, context) -> {
            var auth = authentication.get();
            boolean granted = auth instanceof JwtAuthenticationToken token && hasRole(token.getToken());
            return new AuthorizationDecision(granted);
        };
    }

    /** IATTR_M in realm_access.roles or in resource_access.offboarding-be.roles; another client's role is not enough. */
    @SuppressWarnings("unchecked")
    static boolean hasRole(Jwt jwt) {
        Object realm = jwt.getClaims().get("realm_access");
        if (realm instanceof Map<?, ?> r && r.get("roles") instanceof List<?> roles && roles.contains(ROLE)) {
            return true;
        }
        Object resource = jwt.getClaims().get("resource_access");
        if (resource instanceof Map<?, ?> res && res.get(CLIENT) instanceof Map<?, ?> client) {
            return client.get("roles") instanceof List<?> roles && roles.contains(ROLE);
        }
        return false;
    }
}
