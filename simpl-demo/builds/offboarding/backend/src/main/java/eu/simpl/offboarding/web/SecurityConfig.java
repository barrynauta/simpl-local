package eu.simpl.offboarding.web;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.firewall.RequestRejectedHandler;

/**
 * Token checks in the service itself (D26 style, ARCH-31): signature, expiry, issuer, audience offboarding-be;
 * role IATTR_M only from realm_access.roles (AD-11, OFFB-2/AC5). Every operation requires IATTR_M.
 */
@Configuration
public class SecurityConfig {

    /** Management port (health, metrics): no token, reached only inside the stack and by the orchestrator. */
    @Bean
    @org.springframework.core.annotation.Order(1)
    SecurityFilterChain management(HttpSecurity http, @Value("${management.server.port}") int port) throws Exception {
        http.securityMatcher(req -> req.getLocalPort() == port)
                .authorizeHttpRequests(a -> a.anyRequest().permitAll())
                .csrf(c -> c.disable());
        return http.build();
    }

    @Bean
    @org.springframework.core.annotation.Order(2)
    SecurityFilterChain api(HttpSecurity http, Problems problems) throws Exception {
        JwtAuthenticationConverter conv = new JwtAuthenticationConverter();
        conv.setJwtGrantedAuthoritiesConverter(SecurityConfig::realmRoles);
        http.csrf(c -> c.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .requestCache(c -> c.disable())
                .anonymous(a -> a.disable())
                .authorizeHttpRequests(a -> a.requestMatchers("/error").permitAll()
                        .anyRequest().hasAuthority("ROLE_IATTR_M"))
                .exceptionHandling(e -> e
                        .authenticationEntryPoint((req, res, ex) -> problems.write(req, res, 401,
                                "authenticationRequired", "A valid bearer token is required."))
                        .accessDeniedHandler((req, res, ex) -> problems.write(req, res, 403, "accessDenied",
                                "The role IATTR_M is required.")))
                .oauth2ResourceServer(o -> o
                        .jwt(j -> j.jwtAuthenticationConverter(conv))
                        .authenticationEntryPoint((req, res, ex) -> problems.write(req, res, 401,
                                "authenticationRequired", "A valid bearer token is required."))
                        .accessDeniedHandler((req, res, ex) -> problems.write(req, res, 403, "accessDenied",
                                "The role IATTR_M is required.")));
        return http.build();
    }

    @Bean
    JwtDecoder jwtDecoder(@Value("${spring.security.oauth2.resourceserver.jwt.jwk-set-uri}") String jwks,
                          @Value("${offboarding.issuer}") String issuer,
                          @Value("${offboarding.audience}") String audience) {
        NimbusJwtDecoder d = NimbusJwtDecoder.withJwkSetUri(jwks).build();
        d.setJwtValidator(new DelegatingOAuth2TokenValidator<>(JwtValidators.createDefaultWithIssuer(issuer),
                jwt -> jwt.getAudience() != null && jwt.getAudience().contains(audience)
                        ? OAuth2TokenValidatorResult.success()
                        : OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", "wrong audience",
                        null))));
        return d;
    }

    @Bean
    RequestRejectedHandler requestRejectedHandler(Problems problems) {
        return (req, res, ex) -> problems.write(req, res, 400, "invalidInput", "The request was rejected.");
    }

    static Collection<GrantedAuthority> realmRoles(Jwt jwt) {
        Object ra = jwt.getClaims().get("realm_access");
        if (!(ra instanceof Map<?, ?> m) || !(m.get("roles") instanceof List<?> roles)) {
            return List.of();
        }
        return roles.stream().filter(String.class::isInstance)
                .map(r -> (GrantedAuthority) new SimpleGrantedAuthority("ROLE_" + r)).toList();
    }
}
