package eu.europa.ec.simpl.offboarding.config;

import eu.europa.ec.simpl.offboarding.web.ApiGateFilter;
import eu.europa.ec.simpl.offboarding.web.CorrelationFilter;
import eu.europa.ec.simpl.offboarding.web.ProblemType;
import eu.europa.ec.simpl.offboarding.web.ProblemWriter;
import eu.europa.ec.simpl.offboarding.web.QueryCheck;
import eu.europa.ec.simpl.offboarding.web.RequestContext;
import eu.europa.ec.simpl.offboarding.web.Routes;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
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
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.firewall.RequestRejectedHandler;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Token checks of D26 style (E101): signature from the realm's keys, issuer of realm simpl, audience offboarding-be,
 * expiry with zero clock skew (D122). IATTR_M from realm_access.roles or as a client role of offboarding-be (E114,
 * D154). 401 before 403 before everything else (D153).
 */
@Configuration
public class SecurityConfig {
    public static final String ROLE = "IATTR_M";

    @Bean
    JwtDecoder jwtDecoder(
            @Value("${offboarding.jwks-uri}") String jwks,
            @Value("${offboarding.issuer-uri}") String issuer,
            OffboardingProperties props) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withJwkSetUri(jwks).build();
        OAuth2TokenValidator<Jwt> audience =
                jwt -> jwt.getAudience() != null && jwt.getAudience().contains(props.audience())
                        ? OAuth2TokenValidatorResult.success()
                        : OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", "wrong audience", null));
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                new JwtTimestampValidator(Duration.ZERO), new JwtIssuerValidator(issuer), audience));
        return decoder;
    }

    static Collection<GrantedAuthority> roles(Jwt jwt, String clientId) {
        List<GrantedAuthority> out = new ArrayList<>();
        Object realm = jwt.getClaims().get("realm_access");
        if (realm instanceof Map<?, ?> m && m.get("roles") instanceof Collection<?> c) {
            c.forEach(r -> out.add(new SimpleGrantedAuthority(String.valueOf(r))));
        }
        Object resource = jwt.getClaims().get("resource_access");
        if (resource instanceof Map<?, ?> m
                && m.get(clientId) instanceof Map<?, ?> client
                && client.get("roles") instanceof Collection<?> c) {
            c.forEach(r -> out.add(new SimpleGrantedAuthority(String.valueOf(r))));
        }
        return out;
    }

    @Bean
    SecurityFilterChain api(
            HttpSecurity http,
            ProblemWriter writer,
            OffboardingProperties props,
            @Value("${management.server.port:8081}") int mgmtPort)
            throws Exception {
        RequestMatcher management = r -> r.getLocalPort() == mgmtPort;
        RequestMatcher openapi = r -> Routes.OPENAPI_PATH.equals(r.getRequestURI()) && "GET".equals(r.getMethod());
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(jwt -> roles(jwt, props.audience()));
        http.csrf(c -> c.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .requestCache(c -> c.disable())
                .securityContext(c -> c.requireExplicitSave(true))
                .authorizeHttpRequests(a -> a.requestMatchers(management, openapi)
                        .permitAll()
                        .anyRequest()
                        .hasAuthority(ROLE))
                .oauth2ResourceServer(o -> o.jwt(j -> j.jwtAuthenticationConverter(converter))
                        .authenticationEntryPoint((req, res, ex) -> writer.write(
                                req,
                                res,
                                ProblemType.AUTHENTICATION_REQUIRED,
                                "A valid bearer token is required",
                                null))
                        .accessDeniedHandler((req, res, ex) ->
                                writer.write(req, res, ProblemType.ACCESS_DENIED, "Operation not permitted", null)))
                .exceptionHandling(e -> e.authenticationEntryPoint((req, res, ex) -> writer.write(
                                req,
                                res,
                                ProblemType.AUTHENTICATION_REQUIRED,
                                "A valid bearer token is required",
                                null))
                        .accessDeniedHandler((req, res, ex) ->
                                writer.write(req, res, ProblemType.ACCESS_DENIED, "Operation not permitted", null)));
        return http.build();
    }

    /** Keeps the strict path checks but lets every method through; the route table answers 405 (D153). */
    @Bean
    org.springframework.security.web.firewall.HttpFirewall httpFirewall() {
        org.springframework.security.web.firewall.StrictHttpFirewall f =
                new org.springframework.security.web.firewall.StrictHttpFirewall();
        f.setUnsafeAllowAnyHttpMethod(true);
        return f;
    }

    @Bean
    RequestRejectedHandler requestRejectedHandler(ProblemWriter writer) {
        return (req, res, ex) ->
                writer.write(req, res, ProblemType.INVALID_INPUT, "The request URL is not allowed", null);
    }

    @Bean
    FilterRegistrationBean<CorrelationFilter> correlationFilter() {
        CorrelationFilter f = new CorrelationFilter() {
            @Override
            protected void doFilterInternal(
                    HttpServletRequest req, jakarta.servlet.http.HttpServletResponse res, FilterChain chain)
                    throws jakarta.servlet.ServletException, java.io.IOException {
                Routes.Match m = Routes.match(req.getRequestURI());
                req.setAttribute(RequestContext.OPERATION, Routes.operation(m, req.getMethod()));
                if (m != null && m.participantId() != null) {
                    String p = m.participantId();
                    req.setAttribute(RequestContext.PARTICIPANT, p.length() > 64 ? p.substring(0, 64) : p);
                }
                super.doFilterInternal(req, res, chain);
            }
        };
        FilterRegistrationBean<CorrelationFilter> b = new FilterRegistrationBean<>(f);
        b.setOrder(-300);
        return b;
    }

    @Bean
    FilterRegistrationBean<QueryCheck> queryCheck() {
        FilterRegistrationBean<QueryCheck> b = new FilterRegistrationBean<>(new QueryCheck());
        b.setOrder(-290);
        return b;
    }

    @Bean
    FilterRegistrationBean<OncePerRequestFilter> apiGate(
            ProblemWriter writer, OffboardingProperties props, @Value("${management.server.port:8081}") int mgmtPort) {
        FilterRegistrationBean<OncePerRequestFilter> b =
                new FilterRegistrationBean<>(new ApiGateFilter(writer, props.maxBodyBytes(), mgmtPort));
        b.setOrder(-50);
        return b;
    }
}
