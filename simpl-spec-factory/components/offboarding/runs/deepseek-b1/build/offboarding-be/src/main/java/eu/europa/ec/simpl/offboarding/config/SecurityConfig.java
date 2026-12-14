package eu.europa.ec.simpl.offboarding.config;

import eu.europa.ec.simpl.common.security.TierOneAuthInfo;
import eu.europa.ec.simpl.common.security.TierOneAuthInfoJwtCodec;
import eu.europa.ec.simpl.offboarding.domain.ProblemType;
import eu.europa.ec.simpl.offboarding.observability.Metrics;
import eu.europa.ec.simpl.offboarding.observability.RequestContext;
import eu.europa.ec.simpl.offboarding.web.OperationResolver;
import eu.europa.ec.simpl.offboarding.web.Problems;
import eu.europa.ec.simpl.util.codecs.StringCodec;
import java.time.Duration;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtIssuerValidator;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.www.BasicAuthenticationFilter;
import org.springframework.security.web.firewall.HttpFirewall;
import org.springframework.security.web.firewall.StrictHttpFirewall;

/**
 * Bearer JWT validation (D26, ARCH-31): issuer, audience and expiry with zero clock skew (D122).
 * The role IATTR_M is read from realm_access.roles or from resource_access.offboarding-be.roles
 * (D154); a client role of another client does not grant it. 401 and 403 answer the problem format.
 */
@Configuration
public class SecurityConfig {

    @Bean
    public StringCodec<TierOneAuthInfo> tierOneAuthInfoCodec() {
        // The Simpl starter's AuthServiceAutoConfiguration always builds its base auth service,
        // which needs this codec. The off-boarding service validates tokens with its own decoder
        // (below); this codec is only provided to satisfy the starter wiring.
        return new TierOneAuthInfoJwtCodec();
    }

    @Bean
    public JwtDecoder jwtDecoder(OffboardingProperties props) {
        NimbusJwtDecoder decoder =
                NimbusJwtDecoder.withJwkSetUri(props.getJwksUri()).build();
        OAuth2TokenValidator<Jwt> validator = new DelegatingOAuth2TokenValidator<>(
                new JwtIssuerValidator(props.getIssuerUri()),
                new JwtTimestampValidator(Duration.ZERO),
                new JwtClaimValidator<>("aud", aud -> contains(aud, props.getAudience())));
        decoder.setJwtValidator(validator);
        return decoder;
    }

    @Bean
    public HttpFirewall httpFirewall() {
        StrictHttpFirewall firewall = new StrictHttpFirewall();
        // Let every method reach the dispatcher, so an undeclared method (TRACE, PROPFIND, QUERY)
        // answers 405 methodNotAllowed instead of being rejected by the firewall (D142, D153).
        firewall.setUnsafeAllowAnyHttpMethod(true);
        return firewall;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http, Problems problems, RequestContext ctx, Metrics metrics, OperationResolver operations)
            throws Exception {
        http.csrf(csrf -> csrf.disable())
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth.requestMatchers("/v1/**")
                        .hasRole("IATTR_M")
                        .requestMatchers(
                                "/v3/api-docs",
                                "/v3/api-docs/**",
                                "/swagger-ui/**",
                                "/swagger-ui.html",
                                "/health",
                                "/health/**",
                                "/info",
                                "/metrics",
                                "/metrics/**",
                                "/prometheus",
                                "/prometheus/**",
                                "/actuator",
                                "/actuator/**",
                                "/test",
                                "/test/**")
                        .permitAll()
                        .anyRequest()
                        .denyAll())
                .oauth2ResourceServer(oauth2 -> oauth2.jwt(
                                jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter()))
                        .authenticationEntryPoint((request, response, ex) -> {
                            refused(metrics, operations, request, ProblemType.AUTHENTICATION_REQUIRED);
                            problems.write(
                                    response, ProblemType.AUTHENTICATION_REQUIRED, "A valid bearer token is required");
                        })
                        .accessDeniedHandler((request, response, ex) -> {
                            refused(metrics, operations, request, ProblemType.ACCESS_DENIED);
                            problems.write(response, ProblemType.ACCESS_DENIED, "Operation not permitted");
                        }))
                .addFilterAfter(
                        (request, response, chain) -> {
                            var authentication =
                                    org.springframework.security.core.context.SecurityContextHolder.getContext()
                                            .getAuthentication();
                            if (authentication != null
                                    && authentication.isAuthenticated()
                                    && authentication.getPrincipal() instanceof Jwt jwt) {
                                ctx.operatorId(jwt.getSubject());
                            }
                            chain.doFilter(request, response);
                        },
                        BasicAuthenticationFilter.class);
        return http.build();
    }

    private JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(jwt -> {
            Set<String> roles = new LinkedHashSet<>();
            Map<String, Object> realmAccess = jwt.getClaimAsMap("realm_access");
            if (realmAccess != null) {
                Object realmRoles = realmAccess.get("roles");
                if (realmRoles instanceof List<?> list) {
                    list.forEach(r -> roles.add(String.valueOf(r)));
                }
            }
            Map<String, Object> resourceAccess = jwt.getClaimAsMap("resource_access");
            if (resourceAccess != null) {
                Object client = resourceAccess.get("offboarding-be");
                if (client instanceof Map<?, ?> clientMap) {
                    Object clientRoles = clientMap.get("roles");
                    if (clientRoles instanceof List<?> list) {
                        list.forEach(r -> roles.add(String.valueOf(r)));
                    }
                }
            }
            return roles.stream()
                    .map(role -> new SimpleGrantedAuthority("ROLE_" + role))
                    .collect(Collectors.toList());
        });
        return converter;
    }

    private static void refused(
            Metrics metrics,
            OperationResolver operations,
            jakarta.servlet.http.HttpServletRequest request,
            ProblemType type) {
        String operation = operations.resolve(request);
        if (operation != null) {
            metrics.refused(operation, String.valueOf(type.status()), type.suffix());
        }
    }

    private static boolean contains(Object aud, String expected) {
        if (aud instanceof String value) {
            return expected.equals(value);
        }
        if (aud instanceof List<?> list) {
            return list.stream().anyMatch(expected::equals);
        }
        return false;
    }
}
