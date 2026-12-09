package eu.simpl.onboarding.config;

import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Settings of the component. Every value comes from application.yml, which maps the environment
 * variables named in decision E6 (ONBOARDING_*) onto these keys.
 */
@ConfigurationProperties(prefix = "onboarding")
public record OnboardingProperties(
        boolean eidasEnabled,
        Duration expiryHourLength,
        Duration expiryJobInterval,
        Duration evaluationTimeout,
        Duration stuckJobInterval,
        Duration retentionPeriod,
        Duration retentionJobInterval,
        Duration accountDeletionJobInterval,
        long maxDocumentBytes,
        List<String> corsAllowedOrigins,
        String uiBaseUrl,
        Clients clients,
        Notification notification) {

    public record Clients(
            Duration connectTimeout,
            Duration readTimeout,
            Duration validationTimeout,
            String identityProviderUrl,
            String sapUrl,
            String sapAssignPath,
            String eidasUserinfoUrl,
            String keycloakUrl,
            String keycloakRealm,
            String serviceClientId,
            String serviceClientSecret,
            String notaryRealm,
            String notaryClientId,
            String notaryClientSecret,
            String notaryRole,
            List<String> notaryEmails) {
    }

    public record Notification(
            boolean enabled,
            String appriseUrl,
            String mailUrl,
            int maxAttempts,
            Duration backoff) {
    }
}
