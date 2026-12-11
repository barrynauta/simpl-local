package eu.europa.ec.simpl.onboarding.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Component configuration, read from the environment (MACH-07). Names follow decision E6.
 *
 * @param eidasEnabled the eIDAS login feature switch (D24, D68)
 * @param expiryHourLength length of one HOUR of an expiration timeframe; test knob only (E6)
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
        Duration jobLockAtMost,
        int jobPageSize,
        long maxDocumentBytes,
        int maxPageSize,
        String corsAllowedOrigins,
        String uiBaseUrl,
        String applicantRealm,
        int evaluationThreads,
        Dependencies dependencies,
        Keycloak keycloak,
        Notification notification) {

    /** Outgoing dependencies (D17, D22, D24). */
    public record Dependencies(
            String identityProviderUrl,
            String securityAttributesProviderUrl,
            String eidasUserinfoUrl,
            Duration connectTimeout,
            Duration readTimeout,
            Duration validatorReadTimeout,
            java.util.List<String> validatorAllowedPrefixes) {

        /** Allowed validation URI prefixes (OWA-API7); empty means any http or https URI. */
        public java.util.List<String> validatorAllowedPrefixes() {
            return validatorAllowedPrefixes == null ? java.util.List.of() : validatorAllowedPrefixes;
        }
    }

    /** Keycloak service accounts used by the backend's own calls. */
    public record Keycloak(
            String url,
            String serviceRealm,
            String serviceClientId,
            String serviceClientSecret,
            String notaryRealm,
            String notaryClientId,
            String notaryClientSecret) {}

    /** E-mail through the Apprise notification abstraction (D20). */
    public record Notification(
            boolean enabled, String appriseUrl, String targetTemplate, int retries, Duration backoff) {}
}
