package eu.europa.ec.simpl.onboarding.web;

import com.nimbusds.jwt.JWT;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.JWTParser;
import java.text.ParseException;
import java.util.Collection;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

/**
 * Resolves a {@link Caller} controller parameter from the Authorization header. As upstream (E2, iaa-common
 * TierOneAuthInfoJwtCodec), the token is only decoded with the Nimbus library: the Tier 1 gateway in front has already
 * checked signature, issuer, expiry and the role per method and path. No token or an unreadable token answers 401.
 */
@Component
public class CallerResolver implements HandlerMethodArgumentResolver {

    private static final String BEARER = "Bearer ";

    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return Caller.class.equals(parameter.getParameterType());
    }

    @Override
    public Caller resolveArgument(
            MethodParameter parameter,
            ModelAndViewContainer mavContainer,
            NativeWebRequest webRequest,
            WebDataBinderFactory binderFactory) {
        return resolve(webRequest.getHeader(HttpHeaders.AUTHORIZATION));
    }

    /**
     * Decodes the bearer token of an Authorization header value.
     *
     * @throws ApiException 401 when the header is missing or the token cannot be decoded
     */
    public static Caller resolve(String authorization) {
        if (authorization == null || !authorization.regionMatches(true, 0, BEARER, 0, BEARER.length())) {
            throw ApiException.unauthorized("Authentication is required");
        }
        String token = authorization.substring(BEARER.length()).trim();
        try {
            JWT jwt = JWTParser.parse(token);
            JWTClaimsSet claims = jwt.getJWTClaimsSet();
            String subject = claims.getSubject();
            if (subject == null || subject.isBlank()) {
                throw ApiException.unauthorized("Authentication is required");
            }
            return new Caller(
                    subject,
                    stringClaim(claims, "preferred_username"),
                    stringClaim(claims, "given_name"),
                    stringClaim(claims, "family_name"),
                    stringClaim(claims, "email"),
                    roles(claims),
                    "eidas".equalsIgnoreCase(stringClaim(claims, "idp")),
                    token,
                    claims.getClaims());
        } catch (ParseException e) {
            throw ApiException.unauthorized("Authentication is required");
        }
    }

    private static String stringClaim(JWTClaimsSet claims, String name) {
        Object value = claims.getClaim(name);
        if (value instanceof Collection<?> list) {
            return list.isEmpty() ? null : String.valueOf(list.iterator().next());
        }
        return value == null ? null : String.valueOf(value);
    }

    private static Set<String> roles(JWTClaimsSet claims) {
        Set<String> roles = new HashSet<>();
        addAll(roles, claims.getClaim("client-roles"));
        Object realmAccess = claims.getClaim("realm_access");
        if (realmAccess instanceof Map<?, ?> map) {
            addAll(roles, map.get("roles"));
        }
        return Set.copyOf(roles);
    }

    private static void addAll(Set<String> target, Object value) {
        if (value instanceof Collection<?> list) {
            list.forEach(item -> target.add(String.valueOf(item)));
        } else if (value instanceof String single) {
            target.add(single);
        }
    }
}
