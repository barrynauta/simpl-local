package eu.simpl.onboarding.config;

import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Component configuration from environment variables (E6). */
@ConfigurationProperties(prefix = "onboarding")
public record OnboardingProperties(
        Jwt jwt,
        Keycloak keycloak,
        Endpoints endpoints,
        Mail mail,
        Duration expiryHourLength,
        Duration expiryJobInterval,
        Duration evaluationTimeout,
        Duration stuckJobInterval,
        Duration retentionPeriod,
        Duration retentionJobInterval,
        Duration accountDeletionJobInterval,
        Duration mailJobInterval,
        int maxRequestsPerApplicant,
        int maxSubmissionsPerRequest,
        long maxDocumentBytes,
        long maxBodyBytes,
        boolean eidasEnabled,
        String eidasTrustList,
        String validationAllowedHosts,
        String corsAllowedOrigins,
        int evaluationThreads,
        int evaluationQueue) {

    public record Jwt(String issuer, String jwkSetUri, String audiences) {
        public List<String> audienceList() {
            return split(audiences);
        }
    }

    public record Keycloak(String adminBaseUrl, String applicantsGroup) {
    }

    public record Endpoints(String idp, String sap, String usersRoles, String tier1Auth) {
    }

    public record Mail(String from, String uiUrl) {
    }

    public List<String> allowedValidationHosts() {
        return split(validationAllowedHosts).stream().map(String::toLowerCase).toList();
    }

    public List<String> corsOrigins() {
        return split(corsAllowedOrigins);
    }

    static List<String> split(String value) {
        if (value == null || value.isBlank()) {
            return List.of();
        }
        return Arrays.stream(value.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
    }
}
