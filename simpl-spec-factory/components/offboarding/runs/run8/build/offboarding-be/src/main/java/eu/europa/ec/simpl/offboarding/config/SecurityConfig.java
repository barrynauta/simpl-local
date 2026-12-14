package eu.europa.ec.simpl.offboarding.config;

import eu.europa.ec.simpl.offboarding.domain.ProblemType;
import eu.europa.ec.simpl.offboarding.web.ManagementPort;
import eu.europa.ec.simpl.offboarding.web.ProblemWriter;
import eu.europa.ec.simpl.offboarding.web.RequestGateFilter;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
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
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtIssuerValidator;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import org.springframework.security.web.firewall.HttpStatusRequestRejectedHandler;
import org.springframework.security.web.firewall.RequestRejectedHandler;
import org.springframework.security.web.firewall.StrictHttpFirewall;
import org.springframework.security.web.util.matcher.RequestMatcher;

/**
 * Authentication and authorisation first (D120: 401, then 403): a bearer token of the issuer, with the audience
 * offboarding-be, checked with zero clock skew (D122), and the role IATTR_M as realm role or client role of
 * offboarding-be. Management paths are open on the management port only. Every refusal is a problem answer.
 */
@Configuration
public class SecurityConfig {

    @Bean
    JwtDecoder jwtDecoder(
            @Value("${offboarding.jwk-set-uri}") String jwkSetUri,
            @Value("${offboarding.issuer}") String issuer,
            OffboardingProperties properties) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withJwkSetUri(jwkSetUri).build();
        OAuth2TokenValidator<Jwt> audience =
                jwt -> jwt.getAudience() != null && jwt.getAudience().contains(properties.requiredAudience())
                        ? OAuth2TokenValidatorResult.success()
                        : OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", "Wrong audience", null));
        OAuth2TokenValidator<Jwt> subject =
                jwt -> jwt.getSubject() != null && !jwt.getSubject().isBlank()
                        ? OAuth2TokenValidatorResult.success()
                        : OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", "No subject", null));
        JwtTimestampValidator time = new JwtTimestampValidator(Duration.ZERO);
        decoder.setJwtValidator(
                new DelegatingOAuth2TokenValidator<>(time, new JwtIssuerValidator(issuer), audience, subject));
        return decoder;
    }

    /** Roles from realm_access.roles and resource_access.{client}.roles. */
    static Converter<Jwt, AbstractAuthenticationToken> roles(String clientId) {
        return jwt -> {
            Collection<GrantedAuthority> authorities = new ArrayList<>();
            addRoles(authorities, jwt.getClaim("realm_access"));
            Object resources = jwt.getClaim("resource_access");
            if (resources instanceof Map<?, ?> map) {
                addRoles(authorities, map.get(clientId));
            }
            return new JwtAuthenticationToken(jwt, authorities, jwt.getSubject());
        };
    }

    private static void addRoles(Collection<GrantedAuthority> authorities, Object holder) {
        if (holder instanceof Map<?, ?> map && map.get("roles") instanceof List<?> list) {
            for (Object role : list) {
                authorities.add(new SimpleGrantedAuthority("ROLE_" + role));
            }
        }
    }

    @Bean
    ManagementPort managementPort(@Value("${offboarding.management-port}") int port) {
        return new ManagementPort(port);
    }

    @Bean
    SecurityFilterChain api(
            HttpSecurity http, ProblemWriter problems, OffboardingProperties properties, ManagementPort managementPort)
            throws Exception {
        RequestMatcher management = request -> request.getLocalPort() == managementPort.port();
        http.csrf(c -> c.disable())
                .cors(c -> c.disable())
                .httpBasic(b -> b.disable())
                .formLogin(f -> f.disable())
                .logout(l -> l.disable())
                .requestCache(r -> r.disable())
                .anonymous(a -> {})
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(a -> a.requestMatchers(management)
                        .permitAll()
                        .requestMatchers(HttpMethod.GET, RequestGateFilter.OPENAPI_PATH)
                        .permitAll()
                        .requestMatchers("/error")
                        .permitAll()
                        .anyRequest()
                        .hasRole(properties.requiredRole()))
                .oauth2ResourceServer(o -> o.jwt(j -> j.jwtAuthenticationConverter(roles(properties.clientId())))
                        .authenticationEntryPoint((req, res, e) -> {
                            res.setHeader("WWW-Authenticate", "Bearer");
                            problems.write(
                                    req, res, ProblemType.AUTHENTICATION_REQUIRED, "A valid bearer token is required.");
                        })
                        .accessDeniedHandler((req, res, e) -> problems.write(
                                req,
                                res,
                                ProblemType.ACCESS_DENIED,
                                "The role " + properties.requiredRole() + " is required.")))
                .exceptionHandling(e -> e.authenticationEntryPoint((req, res, ex) -> {
                            res.setHeader("WWW-Authenticate", "Bearer");
                            problems.write(
                                    req, res, ProblemType.AUTHENTICATION_REQUIRED, "A valid bearer token is required.");
                        })
                        .accessDeniedHandler((req, res, ex) -> problems.write(
                                req,
                                res,
                                ProblemType.ACCESS_DENIED,
                                "The role " + properties.requiredRole() + " is required.")))
                .addFilterAfter(
                        new RequestGateFilter(problems, properties, managementPort.port()), AuthorizationFilter.class);
        return http.build();
    }

    /** Any method reaches the gate, which answers 405 with Allow (D120); other rejections are 400. */
    @Bean
    StrictHttpFirewall httpFirewall() {
        StrictHttpFirewall firewall = new StrictHttpFirewall();
        firewall.setUnsafeAllowAnyHttpMethod(true);
        return firewall;
    }

    @Bean
    RequestRejectedHandler requestRejectedHandler(ProblemWriter problems) {
        HttpStatusRequestRejectedHandler fallback = new HttpStatusRequestRejectedHandler(400);
        return (request, response, e) -> {
            try {
                problems.write(request, response, ProblemType.INVALID_INPUT, "The request was rejected.");
            } catch (RuntimeException ex) {
                fallback.handle(request, response, e);
            }
        };
    }
}
