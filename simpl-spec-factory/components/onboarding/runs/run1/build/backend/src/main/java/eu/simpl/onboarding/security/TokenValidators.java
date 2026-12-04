package eu.simpl.onboarding.security;

import java.util.List;
import java.util.Set;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;

/** Audience and end-user checks added to the framework's signature, issuer and expiry validation (decision D26). */
public final class TokenValidators {

    private TokenValidators() {}

    /** The token audience must contain one of the configured audiences. */
    public static OAuth2TokenValidator<Jwt> audience(Set<String> allowed) {
        return jwt -> {
            List<String> audience = jwt.getAudience();
            if (audience != null && audience.stream().anyMatch(allowed::contains)) {
                return OAuth2TokenValidatorResult.success();
            }
            return failure("The token audience is not accepted");
        };
    }

    /** Only end-user tokens: no client credentials (service account) token and a subject must be present. */
    public static OAuth2TokenValidator<Jwt> endUser() {
        return jwt -> {
            String username = jwt.getClaimAsString("preferred_username");
            boolean serviceAccount = jwt.hasClaim("client_id")
                    || jwt.hasClaim("clientId")
                    || (username != null && username.startsWith("service-account-"));
            if (serviceAccount || jwt.getSubject() == null || jwt.getSubject().isBlank()) {
                return failure("Only end-user tokens are accepted");
            }
            return OAuth2TokenValidatorResult.success();
        };
    }

    private static OAuth2TokenValidatorResult failure(String description) {
        return OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", description, null));
    }
}
