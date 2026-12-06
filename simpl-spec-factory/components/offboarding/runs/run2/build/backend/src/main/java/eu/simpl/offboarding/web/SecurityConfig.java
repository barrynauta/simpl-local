package eu.simpl.offboarding.web;

import eu.simpl.offboarding.config.OffboardingProperties;
import eu.simpl.offboarding.domain.ProblemType;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.firewall.RequestRejectedHandler;

/**
 * Token checks of AD-11 and D26: signature, issuer, audience and expiry (Spring Security resource server); role
 * IATTR_M from realm_access.roles only, never from a client role (OFFB-2 AC5).
 */
@Configuration
public class SecurityConfig {

    public static final String ROLE = "IATTR_M";

    /** The management port (health probes and metrics) is inside the stack only and needs no token. */
    @Bean
    @org.springframework.core.annotation.Order(1)
    SecurityFilterChain management(HttpSecurity http,
            @org.springframework.beans.factory.annotation.Value("${management.server.port}") int managementPort)
            throws Exception {
        http.securityMatcher(request -> request.getLocalPort() == managementPort)
                .csrf(c -> c.disable())
                .requestCache(r -> r.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(a -> a.anyRequest().permitAll());
        return http.build();
    }

    @Bean
    @org.springframework.core.annotation.Order(2)
    SecurityFilterChain api(HttpSecurity http, ProblemWriter problems) throws Exception {
        http.csrf(c -> c.disable())
                .cors(c -> c.disable())
                .httpBasic(b -> b.disable())
                .formLogin(f -> f.disable())
                .logout(l -> l.disable())
                .requestCache(r -> r.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(a -> a
                        .requestMatchers("/v1/openapi.yaml", "/error").permitAll()
                        .anyRequest().hasAuthority(ROLE))
                .oauth2ResourceServer(o -> o
                        .jwt(j -> j.jwtAuthenticationConverter(jwtConverter()))
                        .authenticationEntryPoint((req, res, e) -> problems.write(req, res,
                                ProblemType.AUTHENTICATION_REQUIRED, "A valid bearer token is required"))
                        .accessDeniedHandler((req, res, e) -> problems.write(req, res, ProblemType.ACCESS_DENIED,
                                "Operation not permitted")))
                .exceptionHandling(e -> e
                        .authenticationEntryPoint((req, res, ex) -> problems.write(req, res,
                                ProblemType.AUTHENTICATION_REQUIRED, "A valid bearer token is required"))
                        .accessDeniedHandler((req, res, ex) -> {
                            var auth = org.springframework.security.core.context.SecurityContextHolder.getContext()
                                    .getAuthentication();
                            if (auth != null) {
                                req.setAttribute(RequestAttributes.USER_ID, auth.getName());
                            }
                            problems.write(req, res, ProblemType.ACCESS_DENIED, "Operation not permitted");
                        }));
        return http.build();
    }

    static JwtAuthenticationConverter jwtConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(SecurityConfig::realmRoles);
        converter.setPrincipalClaimName("sub");
        return converter;
    }

    static Collection<GrantedAuthority> realmRoles(Jwt jwt) {
        List<GrantedAuthority> roles = new ArrayList<>();
        Object realm = jwt.getClaims().get("realm_access");
        if (realm instanceof Map<?, ?> m && m.get("roles") instanceof Collection<?> list) {
            for (Object r : list) {
                if (r instanceof String s) {
                    roles.add(new SimpleGrantedAuthority(s));
                }
            }
        }
        return roles;
    }

    @Bean
    RequestRejectedHandler requestRejectedHandler(ProblemWriter problems) {
        return (req, res, e) -> problems.write(req, res, ProblemType.INVALID_INPUT, "The request URL is not valid");
    }

    @Bean
    FilterRegistrationBean<Filters.AccessLog> accessLogFilter() {
        FilterRegistrationBean<Filters.AccessLog> bean = new FilterRegistrationBean<>(new Filters.AccessLog());
        bean.setOrder(Ordered.HIGHEST_PRECEDENCE + 10);
        return bean;
    }

    @Bean
    FilterRegistrationBean<Filters.MethodGuard> methodGuardFilter(ProblemWriter problems) {
        FilterRegistrationBean<Filters.MethodGuard> bean = new FilterRegistrationBean<>(new Filters.MethodGuard(problems));
        bean.setOrder(-200);
        return bean;
    }

    @Bean
    FilterRegistrationBean<Filters.RequestGuard> requestGuardFilter(ProblemWriter problems,
                                                                    OffboardingProperties props) {
        FilterRegistrationBean<Filters.RequestGuard> bean =
                new FilterRegistrationBean<>(new Filters.RequestGuard(problems, props));
        bean.setOrder(0);
        return bean;
    }
}
