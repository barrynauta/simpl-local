package eu.europa.ec.simpl.schemamanager.config;

import eu.europa.ec.simpl.schemamanager.api.ProblemWriter;
import eu.europa.ec.simpl.schemamanager.domain.ProblemType;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.actuate.autoconfigure.security.servlet.EndpointRequest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.core.convert.converter.Converter;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.firewall.HttpFirewall;
import org.springframework.security.web.firewall.RequestRejectedHandler;
import org.springframework.security.web.firewall.StrictHttpFirewall;

/**
 * Authentication and authorisation. Upstream the Tier 1 gateway checks the token and the role table
 * (D26, D27); this build copies that role table into the component (D26 allows it) and validates the
 * Keycloak tokens with Spring Security's OAuth 2.0 resource server (REUSE-01): signature, issuer,
 * expiry and audience. Roles are read from realm_access.roles (D39).
 */
@Configuration
public class SecurityConfig {

    public static final String ADMIN = "GA_SCHEMA_ADMIN";
    public static final String VIEWER = "GA_SCHEMA_VIEWER";
    private static final Logger LOG = LoggerFactory.getLogger(SecurityConfig.class);

    /** Health and metrics need no token. */
    @Bean
    @Order(1)
    SecurityFilterChain managementFilterChain(HttpSecurity http) throws Exception {
        // Health and metrics on the management port, which is not published outside the stack network.
        http.securityMatcher(EndpointRequest.toAnyEndpoint())
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth.anyRequest().permitAll());
        return http.build();
    }

    /**
     * The role table of D27 and D28.
     *
     * @param http security builder
     * @param problems problem writer for 401 and 403
     * @return the filter chain
     * @throws Exception from the builder
     */
    @Bean
    @Order(2)
    SecurityFilterChain securityFilterChain(HttpSecurity http, ProblemWriter problems) throws Exception {
        http.csrf(csrf -> csrf.disable())
                .cors(cors -> cors.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth.requestMatchers("/error", "/openapi.yaml")
                        .permitAll()
                        .requestMatchers(HttpMethod.GET, "/schemas", "/schemas/**")
                        .hasAnyAuthority(ADMIN, VIEWER)
                        .requestMatchers(HttpMethod.POST, "/schemas", "/schemas/*/versions")
                        .hasAuthority(ADMIN)
                        .requestMatchers(HttpMethod.PATCH, "/schemas/*")
                        .hasAuthority(ADMIN)
                        .requestMatchers(HttpMethod.POST, "/webhooks")
                        .authenticated()
                        .requestMatchers(HttpMethod.GET, "/webhooks")
                        .hasAuthority(ADMIN)
                        .requestMatchers(HttpMethod.DELETE, "/webhooks/*")
                        .hasAuthority(ADMIN)
                        .anyRequest()
                        .authenticated())
                .oauth2ResourceServer(oauth -> oauth.jwt(
                                jwt -> jwt.jwtAuthenticationConverter(new RealmRoleConverter()))
                        .authenticationEntryPoint((request, response, e) -> {
                            LOG.info("Authentication failed on {} {}", request.getMethod(), request.getRequestURI());
                            problems.write(response, ProblemType.UNAUTHORIZED, "Invalid or expired token", List.of());
                        })
                        .accessDeniedHandler((request, response, e) -> {
                            LOG.info("Access denied on {} {}", request.getMethod(), request.getRequestURI());
                            problems.write(
                                    response,
                                    ProblemType.FORBIDDEN,
                                    "Access to the requested resource is forbidden.",
                                    List.of());
                        }))
                .exceptionHandling(
                        handling -> handling.authenticationEntryPoint((request, response, e) -> problems.write(
                                        response, ProblemType.UNAUTHORIZED, "Invalid or expired token", List.of()))
                                .accessDeniedHandler((request, response, e) -> problems.write(
                                        response,
                                        ProblemType.FORBIDDEN,
                                        "Access to the requested resource is forbidden.",
                                        List.of())))
                .addFilterAfter(new UserLogContext(), BearerTokenAuthenticationFilter.class);
        return http.build();
    }

    /**
     * A request the firewall rejects (for example an encoded slash) still gets a problem answer.
     *
     * @param problems problem writer
     * @return the handler
     */
    @Bean
    HttpFirewall httpFirewall() {
        // TRACE and other methods reach Spring MVC, which answers 405 with an Allow header; an encoded
        // percent sign reaches the controllers, so that an unknown version answers 404 (D48).
        StrictHttpFirewall firewall = new StrictHttpFirewall();
        firewall.setUnsafeAllowAnyHttpMethod(true);
        firewall.setAllowUrlEncodedPercent(true);
        return firewall;
    }

    /**
     * Requests the firewall still rejects answer 400 as a problem.
     *
     * @param problems problem writer
     * @return the handler
     */
    @Bean
    RequestRejectedHandler requestRejectedHandler(ProblemWriter problems) {
        return (request, response, e) ->
                problems.write(response, ProblemType.BAD_REQUEST, "The request is not valid.", List.of());
    }

    /**
     * JWT decoder: keys from the JWK set of the identity provider, issuer and audience checked.
     *
     * @param jwkSetUri JWK set URI reachable from the container
     * @param issuer expected issuer (the public Keycloak URL)
     * @param audience expected audience
     * @return the decoder
     */
    @Bean
    NimbusJwtDecoder jwtDecoder(
            @Value("${schema-manager.security.jwk-set-uri}") String jwkSetUri,
            @Value("${schema-manager.security.issuer}") String issuer,
            @Value("${schema-manager.security.audience}") String audience) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withJwkSetUri(jwkSetUri).build();
        OAuth2TokenValidator<Jwt> audienceValidator =
                token -> token.getAudience() != null && token.getAudience().contains(audience)
                        ? OAuth2TokenValidatorResult.success()
                        : OAuth2TokenValidatorResult.failure(
                                new OAuth2Error("invalid_token", "The token audience is not accepted", null));
        decoder.setJwtValidator(
                new DelegatingOAuth2TokenValidator<>(JwtValidators.createDefaultWithIssuer(issuer), audienceValidator));
        return decoder;
    }

    /** Maps realm_access.roles of a Keycloak token to authorities. */
    static final class RealmRoleConverter implements Converter<Jwt, AbstractAuthenticationToken> {

        @Override
        public AbstractAuthenticationToken convert(Jwt jwt) {
            return new JwtAuthenticationToken(jwt, roles(jwt), jwt.getClaimAsString("preferred_username"));
        }

        static Collection<GrantedAuthority> roles(Jwt jwt) {
            Object realmAccess = jwt.getClaims().get("realm_access");
            if (!(realmAccess instanceof Map<?, ?> map) || !(map.get("roles") instanceof Collection<?> roles)) {
                return List.of();
            }
            return roles.stream()
                    .filter(String.class::isInstance)
                    .map(role -> (GrantedAuthority) new SimpleGrantedAuthority((String) role))
                    .toList();
        }
    }
}
