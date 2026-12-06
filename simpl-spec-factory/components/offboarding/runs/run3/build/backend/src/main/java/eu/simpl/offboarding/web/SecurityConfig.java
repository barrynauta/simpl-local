package eu.simpl.offboarding.web;

import eu.simpl.offboarding.config.OffboardingProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtIssuerValidator;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.SecurityFilterChain;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/** Token validation by the service itself (D26 style, ARCH-31, E111, D122) and the IATTR_M rule (OB-R11, E114). */
@Configuration
public class SecurityConfig {
    public static final String ROLE = "IATTR_M";

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http, JwtDecoder decoder, Problems problems) throws Exception {
        http.csrf(c -> c.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .httpBasic(b -> b.disable())
                .formLogin(f -> f.disable())
                .logout(l -> l.disable())
                .requestCache(r -> r.disable())
                .anonymous(a -> a.disable())
                .authorizeHttpRequests(a -> a
                        .requestMatchers("/v1/openapi.yaml").permitAll()
                        .requestMatchers("/v1/**").hasAuthority(ROLE)
                        .anyRequest().permitAll())
                .oauth2ResourceServer(o -> o
                        .jwt(j -> j.decoder(decoder).jwtAuthenticationConverter(
                                jwt -> new JwtAuthenticationToken(jwt, roles(jwt), jwt.getSubject())))
                        .authenticationEntryPoint((req, res, ex) -> problems.write(req, res,
                                ProblemType.AUTHENTICATION_REQUIRED, "A valid bearer token is required"))
                        .accessDeniedHandler((req, res, ex) -> problems.write(req, res,
                                ProblemType.ACCESS_DENIED, "Operation not permitted")))
                .exceptionHandling(e -> e
                        .authenticationEntryPoint((req, res, ex) -> problems.write(req, res,
                                ProblemType.AUTHENTICATION_REQUIRED, "A valid bearer token is required"))
                        .accessDeniedHandler((req, res, ex) -> problems.write(req, res,
                                ProblemType.ACCESS_DENIED, "Operation not permitted")));
        return http.build();
    }

    @Bean
    public JwtDecoder jwtDecoder(OffboardingProperties p) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withJwkSetUri(p.jwksUri()).build();
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                new JwtTimestampValidator(Duration.ZERO),
                new JwtIssuerValidator(p.issuer()),
                audience(p.audience())));
        return decoder;
    }

    static OAuth2TokenValidator<Jwt> audience(String audience) {
        return jwt -> jwt.getAudience() != null && jwt.getAudience().contains(audience)
                ? OAuth2TokenValidatorResult.success()
                : OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", "Wrong audience", null));
    }

    /** Roles from realm_access.roles and from the client roles of offboarding-be (E114). */
    static Collection<GrantedAuthority> roles(Jwt jwt) {
        List<GrantedAuthority> out = new ArrayList<>();
        addRoles(out, jwt.getClaimAsMap("realm_access"));
        Map<String, Object> resource = jwt.getClaimAsMap("resource_access");
        if (resource != null && resource.get("offboarding-be") instanceof Map<?, ?> client) {
            addRoles(out, client);
        }
        return out;
    }

    private static void addRoles(List<GrantedAuthority> out, Map<?, ?> claim) {
        if (claim != null && claim.get("roles") instanceof Collection<?> roles) {
            roles.forEach(r -> out.add(new SimpleGrantedAuthority(String.valueOf(r))));
        }
    }
}
