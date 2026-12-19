package eu.simpl.contract.common;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimNames;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtIssuerValidator;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import org.springframework.security.web.util.matcher.RequestMatcher;

/** The filter chain both services use: API key or Keycloak bearer token, stateless, no CORS (D26, D52). */
public final class SecuritySupport {

    private SecuritySupport() {}

    public static ApiException unauthorized() {
        return new ApiException(ErrorCode.UNAUTHORIZED, "Missing or invalid credentials");
    }

    /**
     * The access token decoder of D26: signature (JWKS), issuer, audience and expiry on every call. No clock skew is
     * allowed, so a token is refused with 401 from the second it expires (E2).
     */
    public static JwtDecoder jwtDecoder(String jwkSetUri, String issuer, List<String> audiences) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withJwkSetUri(jwkSetUri).build();
        decoder.setJwtValidator(tokenValidator(issuer, audiences));
        return decoder;
    }

    static OAuth2TokenValidator<Jwt> tokenValidator(String issuer, List<String> audiences) {
        List<OAuth2TokenValidator<Jwt>> validators = new ArrayList<>();
        validators.add(new JwtTimestampValidator(Duration.ZERO));
        validators.add(new JwtClaimValidator<Object>(JwtClaimNames.EXP, exp -> exp != null));
        if (issuer != null && !issuer.isBlank()) {
            validators.add(new JwtIssuerValidator(issuer));
        }
        List<String> accepted = audiences == null
                ? List.of()
                : audiences.stream().filter(a -> a != null && !a.isBlank()).toList();
        if (!accepted.isEmpty()) {
            validators.add(new JwtClaimValidator<List<String>>(
                    JwtClaimNames.AUD, aud -> aud != null && aud.stream().anyMatch(accepted::contains)));
        }
        return new DelegatingOAuth2TokenValidator<>(validators);
    }

    /**
     * Builds the chain. {@code userOperations} matches the user-facing operations of D26; every other operation is an
     * API key operation, where a request without a valid key answers 401 before anything else (D24, D28).
     */
    public static SecurityFilterChain chain(
            HttpSecurity http,
            ApiKeyRegistry keys,
            ProblemWriter writer,
            RequestMatcher userOperations,
            OperationScopes scopes,
            String... publicPaths)
            throws Exception {
        http.csrf(c -> c.disable())
                .cors(c -> c.disable())
                .httpBasic(b -> b.disable())
                .formLogin(f -> f.disable())
                .logout(l -> l.disable())
                .requestCache(r -> r.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(a -> a.requestMatchers(publicPaths)
                        .permitAll()
                        .anyRequest()
                        .authenticated())
                .exceptionHandling(e -> e.authenticationEntryPoint(
                                (req, res, ex) -> writer.write(unauthorized(), req, res))
                        .accessDeniedHandler((req, res, ex) -> writer.write(ApiException.forbidden(), req, res)))
                .oauth2ResourceServer(o -> o.jwt(j -> j.jwtAuthenticationConverter(realmRoles()))
                        .authenticationEntryPoint((req, res, ex) -> writer.write(unauthorized(), req, res)))
                .addFilterBefore(new ApiKeyFilter(keys, writer, userOperations), BearerTokenAuthenticationFilter.class)
                .addFilterAfter(scopes.filter(writer), AuthorizationFilter.class);
        return http.build();
    }

    public static Converter<Jwt, AbstractAuthenticationToken> realmRoles() {
        return jwt -> new JwtAuthenticationToken(jwt, authorities(jwt), jwt.getSubject());
    }

    static Collection<GrantedAuthority> authorities(Jwt jwt) {
        List<GrantedAuthority> result = new ArrayList<>();
        Object realm = jwt.getClaims().get("realm_access");
        if (realm instanceof Map<?, ?> map && map.get("roles") instanceof Collection<?> roles) {
            for (Object role : roles) {
                result.add(new SimpleGrantedAuthority("ROLE_" + role));
            }
        }
        return result;
    }
}
