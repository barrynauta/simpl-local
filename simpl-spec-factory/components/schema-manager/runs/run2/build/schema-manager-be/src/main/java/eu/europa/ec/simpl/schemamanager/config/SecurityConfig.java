package eu.europa.ec.simpl.schemamanager.config;

import eu.europa.ec.simpl.schemamanager.api.AllowedMethods;
import eu.europa.ec.simpl.schemamanager.api.ProblemType;
import eu.europa.ec.simpl.schemamanager.api.ProblemWriter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.WebSecurityCustomizer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.firewall.RequestRejectedHandler;
import org.springframework.security.web.firewall.StrictHttpFirewall;

/**
 * The role table of the Tier 1 gateway, copied into the component as D26 allows (D27, D28):
 * schema reads need GA_SCHEMA_VIEWER or GA_SCHEMA_ADMIN, schema writes GA_SCHEMA_ADMIN, the webhook
 * list and delete GA_SCHEMA_ADMIN, the webhook subscribe any authenticated participant. Tokens are
 * OIDC JWTs from Keycloak, validated with Spring Security (signature, issuer, audience, expiry);
 * roles come from realm_access.roles.
 */
@Configuration
public class SecurityConfig {

    /** Role that allows every schema operation. */
    public static final String ADMIN = "GA_SCHEMA_ADMIN";

    /** Role that allows the schema reads. */
    public static final String VIEWER = "GA_SCHEMA_VIEWER";

    private static final Logger LOG = LoggerFactory.getLogger(SecurityConfig.class);

    /**
     * @param http security builder
     * @param problems problem writer for 401 and 403
     * @return the filter chain
     * @throws Exception when the chain cannot be built
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, ProblemWriter problems) throws Exception {
        http.csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth.requestMatchers(
                                HttpMethod.GET, "/openapi.yaml", "/actuator/health", "/actuator/health/**")
                        .permitAll()
                        .requestMatchers("/error")
                        .permitAll()
                        .requestMatchers(
                                HttpMethod.GET, "/schemas", "/schemas/*", "/schemas/*/versions", "/schemas/*/*")
                        .hasAnyRole(VIEWER, ADMIN)
                        .requestMatchers(HttpMethod.POST, "/schemas", "/schemas/*/versions")
                        .hasRole(ADMIN)
                        .requestMatchers(HttpMethod.PATCH, "/schemas/*")
                        .hasRole(ADMIN)
                        .requestMatchers(HttpMethod.POST, "/webhooks")
                        .authenticated()
                        .requestMatchers(HttpMethod.GET, "/webhooks")
                        .hasRole(ADMIN)
                        .requestMatchers(HttpMethod.DELETE, "/webhooks/*")
                        .hasRole(ADMIN)
                        .requestMatchers(HttpMethod.GET, "/actuator/prometheus")
                        .hasRole(ADMIN)
                        .anyRequest()
                        .authenticated())
                .oauth2ResourceServer(oauth -> oauth.jwt(
                                jwt -> jwt.jwtAuthenticationConverter(authenticationConverter()))
                        .authenticationEntryPoint((request, response, e) -> {
                            LOG.atWarn()
                                    .addKeyValue("path", request.getRequestURI())
                                    .addKeyValue("reason", e.getMessage())
                                    .log("Request without a valid token denied");
                            problems.write(
                                    response, ProblemType.UNAUTHORIZED, ProblemType.UNAUTHORIZED.title(), List.of());
                        })
                        .accessDeniedHandler((request, response, e) -> {
                            LOG.atWarn()
                                    .addKeyValue("path", request.getRequestURI())
                                    .addKeyValue("method", request.getMethod())
                                    .log("Request without the required role denied");
                            problems.write(
                                    response,
                                    ProblemType.FORBIDDEN,
                                    "Access to the requested resource is forbidden.",
                                    List.of());
                        }))
                .exceptionHandling(
                        handling -> handling.authenticationEntryPoint((request, response, e) -> problems.write(
                                response, ProblemType.UNAUTHORIZED, ProblemType.UNAUTHORIZED.title(), List.of())))
                .headers(headers -> headers.contentSecurityPolicy(csp -> csp.policyDirectives("default-src 'none'")));
        return http.build();
    }

    /**
     * The firewall lets only the methods the contract can declare reach the API. OPTIONS is not part of
     * the contract (the UI calls the API through its own origin, so no CORS preflight is needed), so it
     * is rejected here and answered 405 with the declared methods by the handler below.
     *
     * @return the customizer that installs the firewall
     */
    @Bean
    public WebSecurityCustomizer firewallCustomizer() {
        StrictHttpFirewall firewall = new StrictHttpFirewall();
        firewall.setAllowedHttpMethods(List.copyOf(AllowedMethods.STANDARD));
        return web -> web.httpFirewall(firewall);
    }

    /**
     * Answers a request the firewall rejects (for example an encoded slash) with a 400 problem.
     *
     * @param problems problem writer
     * @return the handler
     */
    @Bean
    public RequestRejectedHandler requestRejectedHandler(ProblemWriter problems) {
        return (request, response, e) -> {
            String method = request.getMethod();
            if (method != null && !AllowedMethods.STANDARD.contains(method)) {
                // Tomcat sends TRACE to the error page; the original URI is then in the error attribute.
                Object original = request.getAttribute(jakarta.servlet.RequestDispatcher.ERROR_REQUEST_URI);
                String uri = original instanceof String text ? text : request.getRequestURI();
                String context = request.getContextPath();
                String path = uri.startsWith(context) ? uri.substring(context.length()) : uri;
                String allow = AllowedMethods.forPath(path);
                if (allow == null) {
                    problems.write(
                            response, ProblemType.NOT_FOUND, "The requested resource does not exist.", List.of());
                } else {
                    response.setHeader("Allow", allow);
                    problems.write(
                            response,
                            ProblemType.METHOD_NOT_ALLOWED,
                            "Method " + method + " is not supported for this resource.",
                            List.of());
                }
                return;
            }
            problems.write(response, ProblemType.BAD_REQUEST, "The request URL is not acceptable.", List.of());
        };
    }

    /**
     * @param properties settings
     * @return the decoder that validates signature, expiry, issuer and audience
     */
    @Bean
    public JwtDecoder jwtDecoder(SchemaManagerProperties properties) {
        SchemaManagerProperties.Security security = properties.security();
        NimbusJwtDecoder decoder =
                NimbusJwtDecoder.withJwkSetUri(security.jwkSetUri()).build();
        OAuth2TokenValidator<Jwt> audience =
                jwt -> jwt.getAudience() != null && jwt.getAudience().contains(security.audience())
                        ? OAuth2TokenValidatorResult.success()
                        : OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", "Wrong audience", null));
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefaultWithIssuer(security.issuer()), audience));
        return decoder;
    }

    /** @return converter that maps realm_access.roles to ROLE_ authorities */
    static JwtAuthenticationConverter authenticationConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(SecurityConfig::realmRoles);
        converter.setPrincipalClaimName("preferred_username");
        return converter;
    }

    static Collection<GrantedAuthority> realmRoles(Jwt jwt) {
        List<GrantedAuthority> authorities = new ArrayList<>();
        Object realmAccess = jwt.getClaims().get("realm_access");
        if (realmAccess instanceof Map<?, ?> access && access.get("roles") instanceof Collection<?> roles) {
            for (Object role : roles) {
                if (role instanceof String name) {
                    authorities.add(new SimpleGrantedAuthority("ROLE_" + name));
                }
            }
        }
        return authorities;
    }
}
