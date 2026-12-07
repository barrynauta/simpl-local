package eu.simpl.offboarding.config;

import eu.simpl.offboarding.web.ProblemType;
import eu.simpl.offboarding.web.Problems;
import eu.simpl.offboarding.web.RequestGateFilter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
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
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.firewall.RequestRejectedHandler;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Token and role checks (D5 steps 1 and 2, AD-11, ARCH-31): the service validates every token itself
 * (signature, issuer, audience, expiry with zero clock skew, D122) and requires IATTR_M from realm_access or
 * from the client roles of offboarding-be (E114).
 */
@Configuration
public class SecurityConfig {

    public static final String ROLE = "IATTR_M";
    public static final String ATTR_USER = "offboarding.userId";
    public static final String ATTR_TOKEN = "offboarding.token";

    /** The management port (health, metrics, test clock) is not the API: no token, not published in production. */
    @Bean
    @org.springframework.core.annotation.Order(0)
    SecurityFilterChain managementChain(HttpSecurity http,
                                        @org.springframework.beans.factory.annotation.Value("${management.server.port:8081}") int managementPort) throws Exception {
        http.securityMatcher(request -> request.getLocalPort() == managementPort)
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(a -> a.anyRequest().permitAll());
        return http.build();
    }

    @Bean
    @org.springframework.core.annotation.Order(1)
    SecurityFilterChain securityFilterChain(HttpSecurity http, JwtDecoder decoder, OffboardingProperties props) throws Exception {
        http.csrf(AbstractHttpConfigurer::disable)
                .cors(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .anonymous(AbstractHttpConfigurer::disable)
                .requestCache(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(a -> a
                        .requestMatchers((HttpServletRequest r) -> "/v1/openapi.yaml".equals(r.getRequestURI()) && "GET".equals(r.getMethod())).permitAll()
                        .requestMatchers("/error").permitAll()
                        .anyRequest().hasAuthority(ROLE))
                .oauth2ResourceServer(o -> o
                        .jwt(j -> j.decoder(decoder).jwtAuthenticationConverter(jwt -> toAuthentication(jwt, props.clientId())))
                        .authenticationEntryPoint(SecurityConfig::unauthorized)
                        .accessDeniedHandler((req, res, ex) -> Problems.write(req, res, ProblemType.ACCESS_DENIED, "Operation not permitted")))
                .exceptionHandling(e -> e
                        .authenticationEntryPoint(SecurityConfig::unauthorized)
                        .accessDeniedHandler((req, res, ex) -> Problems.write(req, res, ProblemType.ACCESS_DENIED, "Operation not permitted")))
                .addFilterAfter(new SubjectFilter(), BearerTokenAuthenticationFilter.class);
        return http.build();
    }

    private static void unauthorized(HttpServletRequest req, HttpServletResponse res, Exception ex) throws IOException {
        res.setHeader("WWW-Authenticate", "Bearer");
        Problems.write(req, res, ProblemType.AUTHENTICATION_REQUIRED, "A valid bearer token is required");
    }

    @Bean
    RequestRejectedHandler requestRejectedHandler() {
        return (req, res, ex) -> Problems.write(req, res, ProblemType.INVALID_INPUT, "The request path or query is not valid");
    }

    @Bean
    JwtDecoder jwtDecoder(org.springframework.core.env.Environment env, OffboardingProperties props) {
        String jwkSetUri = env.getRequiredProperty("spring.security.oauth2.resourceserver.jwt.jwk-set-uri");
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withJwkSetUri(jwkSetUri).build();
        OAuth2TokenValidator<Jwt> audience = jwt -> jwt.getAudience() != null && jwt.getAudience().contains(props.audience())
                ? OAuth2TokenValidatorResult.success()
                : OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", "Wrong audience", null));
        OAuth2TokenValidator<Jwt> expiryPresent = jwt -> jwt.getExpiresAt() != null
                ? OAuth2TokenValidatorResult.success()
                : OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", "No expiry", null));
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(List.of(
                new JwtTimestampValidator(Duration.ZERO), expiryPresent, new JwtIssuerValidator(props.issuer()), audience)));
        return decoder;
    }

    @Bean
    FilterRegistrationBean<RequestGateFilter> requestGateFilter(OffboardingProperties props) {
        FilterRegistrationBean<RequestGateFilter> bean = new FilterRegistrationBean<>(new RequestGateFilter(props.maxBodyBytes()));
        bean.setOrder(0);
        return bean;
    }

    static JwtAuthenticationToken toAuthentication(Jwt jwt, String clientId) {
        return new JwtAuthenticationToken(jwt, roles(jwt, clientId), jwt.getSubject());
    }

    @SuppressWarnings("unchecked")
    static Collection<GrantedAuthority> roles(Jwt jwt, String clientId) {
        List<GrantedAuthority> authorities = new ArrayList<>();
        Object realm = jwt.getClaims().get("realm_access");
        if (realm instanceof Map<?, ?> map && map.get("roles") instanceof Collection<?> roles) {
            roles.forEach(r -> authorities.add(new SimpleGrantedAuthority(String.valueOf(r))));
        }
        Object resource = jwt.getClaims().get("resource_access");
        if (resource instanceof Map<?, ?> map && map.get(clientId) instanceof Map<?, ?> client
                && client.get("roles") instanceof Collection<?> roles) {
            roles.forEach(r -> authorities.add(new SimpleGrantedAuthority(String.valueOf(r))));
        }
        return authorities;
    }

    /** Copies the token subject and the raw token to request attributes for the log line and the token exchange. */
    static final class SubjectFilter extends OncePerRequestFilter {
        @Override
        protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
                throws ServletException, IOException {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth instanceof JwtAuthenticationToken token) {
                request.setAttribute(ATTR_USER, token.getToken().getSubject());
                request.setAttribute(ATTR_TOKEN, token.getToken().getTokenValue());
            }
            chain.doFilter(request, response);
        }
    }
}
