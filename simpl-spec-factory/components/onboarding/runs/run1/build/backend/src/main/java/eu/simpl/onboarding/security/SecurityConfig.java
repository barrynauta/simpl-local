package eu.simpl.onboarding.security;

import eu.simpl.onboarding.common.ProblemResponses;
import eu.simpl.onboarding.common.ProblemType;
import eu.simpl.onboarding.config.OnboardingProperties;
import eu.simpl.onboarding.logging.BusinessLog;
import jakarta.servlet.http.HttpServletResponse;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.security.web.firewall.HttpFirewall;
import org.springframework.security.web.firewall.StrictHttpFirewall;
import org.springframework.security.web.header.writers.StaticHeadersWriter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

/**
 * Token validation and role checks for every operation (decisions D5 steps 1 and 2, D6, D26, E2). The component
 * validates every token itself (defence in depth): signature from the realm JWKS, issuer, audience, expiry, end-user
 * token. Roles come from realm_access.roles.
 */
@Configuration
public class SecurityConfig {

    private static final String T2 = Roles.T2IAA_M;
    private static final String NOTARY = Roles.NOTARY;
    private static final String APPLICANT = Roles.APPLICANT;
    private static final String REQ = "/v1/onboardingRequests/*";
    private static final String TPL = "/v1/onboardingProcedureTemplates/*";

    @Bean
    @Order(1)
    SecurityFilterChain managementChain(HttpSecurity http, @Value("${management.server.port:8081}") int managementPort)
            throws Exception {
        http.securityMatcher(request -> request.getLocalPort() == managementPort)
                .authorizeHttpRequests(a -> a.anyRequest().permitAll())
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS));
        return http.build();
    }

    @Bean
    @Order(2)
    SecurityFilterChain apiChain(
            HttpSecurity http,
            AuthenticationEntryPoint entryPoint,
            AccessDeniedHandler deniedHandler,
            @org.springframework.beans.factory.annotation.Qualifier("corsConfigurationSource")
                    CorsConfigurationSource cors)
            throws Exception {
        http.csrf(AbstractHttpConfigurer::disable)
                .cors(c -> c.configurationSource(cors))
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .requestCache(AbstractHttpConfigurer::disable)
                .securityContext(c -> c.requireExplicitSave(true))
                .headers(h -> h.cacheControl(c -> c.disable())
                        .addHeaderWriter(new StaticHeadersWriter("Cache-Control", "no-store"))
                        // texts (titles, details, labels) are English; the representation depends on Accept
                        .addHeaderWriter(new StaticHeadersWriter("Content-Language", "en"))
                        .addHeaderWriter((request, response) -> response.addHeader("Vary", "Accept")))
                .exceptionHandling(e -> e.authenticationEntryPoint(entryPoint).accessDeniedHandler(deniedHandler))
                .oauth2ResourceServer(o -> o.authenticationEntryPoint(entryPoint)
                        .accessDeniedHandler(deniedHandler)
                        .jwt(j -> j.jwtAuthenticationConverter(authenticationConverter())))
                .authorizeHttpRequests(a -> a
                        // container error dispatches (for example TRACE refused by Tomcat) write a problem body
                        .dispatcherTypeMatchers(jakarta.servlet.DispatcherType.ERROR)
                        .permitAll()
                        // templates, rules and template identity attributes
                        .requestMatchers(HttpMethod.GET, "/v1/onboardingProcedureTemplates")
                        .hasAnyRole(T2, APPLICANT)
                        .requestMatchers(HttpMethod.POST, "/v1/onboardingProcedureTemplates")
                        .hasRole(T2)
                        .requestMatchers(HttpMethod.GET, TPL, TPL + "/identityAttributes", TPL + "/validationRules")
                        .hasRole(T2)
                        .requestMatchers(HttpMethod.GET, TPL + "/validationRules/*")
                        .hasRole(T2)
                        .requestMatchers(HttpMethod.PUT, TPL, TPL + "/identityAttributes", TPL + "/validationRules")
                        .hasRole(T2)
                        .requestMatchers(HttpMethod.PUT, TPL + "/validationRules/*")
                        .hasRole(T2)
                        .requestMatchers(HttpMethod.POST, TPL + "/validationRules")
                        .hasRole(T2)
                        .requestMatchers(HttpMethod.DELETE, TPL, TPL + "/validationRules/*")
                        .hasRole(T2)
                        // mime types and catalogues
                        .requestMatchers(HttpMethod.GET, "/v1/mimeTypes/supported")
                        .hasRole(T2)
                        .requestMatchers(HttpMethod.GET, "/v1/mimeTypes", "/v1/mimeTypes/*")
                        .hasAnyRole(T2, NOTARY)
                        .requestMatchers(HttpMethod.POST, "/v1/mimeTypes")
                        .hasRole(T2)
                        .requestMatchers(HttpMethod.PUT, "/v1/mimeTypes/*")
                        .hasRole(T2)
                        .requestMatchers(HttpMethod.DELETE, "/v1/mimeTypes/*")
                        .hasRole(T2)
                        .requestMatchers(HttpMethod.GET, "/v1/eidasAttributes")
                        .hasRole(T2)
                        .requestMatchers(HttpMethod.GET, "/v1/onboardingStatus")
                        .hasAnyRole(APPLICANT, NOTARY, T2)
                        // onboarding requests
                        .requestMatchers(HttpMethod.GET, "/v1/onboardingRequests", REQ)
                        .hasAnyRole(APPLICANT, NOTARY)
                        .requestMatchers(HttpMethod.PATCH, REQ)
                        .hasAnyRole(APPLICANT, NOTARY)
                        .requestMatchers(HttpMethod.DELETE, REQ)
                        .hasAnyRole(APPLICANT, NOTARY)
                        .requestMatchers(HttpMethod.POST, REQ + "/submit")
                        .hasRole(APPLICANT)
                        .requestMatchers(
                                HttpMethod.POST,
                                REQ + "/requestRevision",
                                REQ + "/reject",
                                REQ + "/approve",
                                REQ + "/evaluateFaultRules",
                                REQ + "/documents")
                        .hasRole(NOTARY)
                        .requestMatchers(HttpMethod.PATCH, REQ + "/documents")
                        .hasRole(APPLICANT)
                        .requestMatchers(HttpMethod.GET, REQ + "/documents/*", REQ + "/documents/*/eidasAttributes")
                        .hasAnyRole(APPLICANT, NOTARY)
                        .requestMatchers(HttpMethod.DELETE, REQ + "/documents/*")
                        .hasRole(APPLICANT)
                        .requestMatchers(HttpMethod.POST, REQ + "/documents/*/eidasAttributes")
                        .hasRole(APPLICANT)
                        .requestMatchers(HttpMethod.GET, REQ + "/identityAttributes")
                        .hasRole(NOTARY)
                        .requestMatchers(HttpMethod.PUT, REQ + "/identityAttributes")
                        .hasRole(NOTARY)
                        .requestMatchers(HttpMethod.POST, REQ + "/comments")
                        .hasAnyRole(APPLICANT, NOTARY)
                        // tier 1 v2
                        .requestMatchers(HttpMethod.POST, "/tier1/v2/onboardingRequests")
                        .access(createRequestAccess())
                        .requestMatchers(HttpMethod.GET, "/tier1/v2/user")
                        .hasRole(APPLICANT)
                        .requestMatchers(HttpMethod.DELETE, "/tier1/v2/user")
                        .hasRole(APPLICANT)
                        // participant types, version, unknown routes and undeclared methods: any valid token
                        .anyRequest()
                        .authenticated());
        return http.build();
    }

    /** POST /tier1/v2/onboardingRequests: no Simpl role, or APPLICANT and no other (decision D14). */
    static AuthorizationManager<RequestAuthorizationContext> createRequestAccess() {
        return (authentication, context) -> {
            Authentication auth = authentication.get();
            if (auth instanceof JwtAuthenticationToken token && token.isAuthenticated()) {
                CurrentUser user = CurrentUser.from(token.getToken());
                return new AuthorizationDecision(Roles.mayCreateRequest(user.roles()));
            }
            return new AuthorizationDecision(false);
        };
    }

    static JwtAuthenticationConverter authenticationConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(jwt -> CurrentUser.realmRoles(jwt).stream()
                .map(r -> (org.springframework.security.core.GrantedAuthority)
                        new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_" + r))
                .toList());
        converter.setPrincipalClaimName("preferred_username");
        return converter;
    }

    /**
     * The default firewall rejects methods it does not know (for example QUERY) with 400. This one lets them through,
     * so they are authenticated like any request and then answer 405 with an Allow header (decision D5). The other
     * firewall checks (encoded slashes, path traversal, header values) stay on.
     */
    @Bean
    HttpFirewall httpFirewall() {
        StrictHttpFirewall firewall = new StrictHttpFirewall();
        firewall.setUnsafeAllowAnyHttpMethod(true);
        return firewall;
    }

    @Bean
    JwtDecoder jwtDecoder(
            @Value("${onboarding.security.jwk-set-uri}") String jwkSetUri,
            @Value("${onboarding.security.issuer}") String issuer,
            OnboardingProperties properties) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withJwkSetUri(jwkSetUri).build();
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefaultWithIssuer(issuer),
                TokenValidators.audience(properties.allowedAudiences()),
                TokenValidators.endUser()));
        return decoder;
    }

    @Bean
    AuthenticationEntryPoint problemEntryPoint(ProblemResponses problems, BusinessLog businessLog) {
        return (request, response, exception) -> {
            businessLog
                    .entry(BusinessLog.ACCESS_DENIED, new BusinessLog.Actor("USER", null))
                    .with("httpStatus", HttpServletResponse.SC_UNAUTHORIZED)
                    .with("httpMethod", request.getMethod())
                    .with("path", request.getRequestURI())
                    .log();
            response.setHeader("WWW-Authenticate", "Bearer");
            problems.write(response, ProblemType.AUTHENTICATION_REQUIRED, "A valid bearer token is required");
        };
    }

    @Bean
    AccessDeniedHandler problemAccessDeniedHandler(ProblemResponses problems, BusinessLog businessLog) {
        return (request, response, exception) -> {
            String username = request.getUserPrincipal() == null
                    ? null
                    : request.getUserPrincipal().getName();
            businessLog
                    .entry(BusinessLog.ACCESS_DENIED, BusinessLog.Actor.user(username))
                    .with("httpStatus", HttpServletResponse.SC_FORBIDDEN)
                    .with("httpMethod", request.getMethod())
                    .with("path", request.getRequestURI())
                    .log();
            problems.write(response, ProblemType.ACCESS_DENIED, "The caller has no role that allows this operation");
        };
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource(OnboardingProperties properties) {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(List.copyOf(properties.corsOrigins()));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type", "Accept", "traceparent"));
        config.setMaxAge(3600L);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}
