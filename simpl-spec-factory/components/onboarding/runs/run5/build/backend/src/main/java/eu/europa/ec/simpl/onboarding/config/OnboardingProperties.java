package eu.europa.ec.simpl.onboarding.config;

import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuration of the component, all from the environment (MACH-07). Names follow decision E6 (environment variable
 * names in application.yml) and D68 (backend switch {@code eidas.enabled}).
 */
@ConfigurationProperties(prefix = "onboarding")
public record OnboardingProperties(
        boolean eidasEnabled,
        long maxDocumentBytes,
        long maxBodyBytes,
        List<String> corsAllowedOrigins,
        String uiBaseUrl,
        Expiry expiry,
        Evaluation evaluation,
        Retention retention,
        Duration accountDeletionJobInterval,
        Dependencies dependencies,
        Notification notification) {

    /** Expiry job (D12): interval of the job and the length used for one HOUR (test knob, E6). */
    public record Expiry(Duration jobInterval, Duration hourLength) {}

    /** Rule evaluation (D8, D22, SIMPL-12206). */
    public record Evaluation(Duration timeout, Duration stuckJobInterval, Duration validationTimeout) {}

    /** Retention job (D13, SIMPL-10115, SIMPL-24269). */
    public record Retention(Duration period, Duration jobInterval) {}

    /** Base URLs of the services Onboarding calls (E6: real tier1/v2 paths). */
    public record Dependencies(
            String identityProviderUrl,
            String securityAttributesProviderUrl,
            String eidasUserInfoUrl,
            String keycloakUrl,
            String applicantRealm,
            String authorityRealm,
            Duration connectTimeout,
            Duration readTimeout,
            String serviceAccountClientId,
            String serviceAccountClientSecret,
            String authorityClientId,
            String authorityClientSecret) {}

    /** E-mails through Apprise (D20 as amended, E7). */
    public record Notification(
            boolean enabled, String appriseUrl, String mailUrlTemplate, int maxAttempts, Duration backoff) {}
}
