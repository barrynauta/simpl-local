package eu.simpl.offboarding.config;

import jakarta.validation.constraints.NotBlank;
import java.time.Duration;
import java.time.ZoneId;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Every duration and limit as configuration (E107); environment variables OFFBOARDING_* bind here.
 * The three e-mail values are mandatory: without them the service refuses to start (OFFB-12/AC11).
 */
@Validated
@ConfigurationProperties(prefix = "offboarding")
public record OffboardingProperties(
        Duration callTimeout,
        List<Duration> retryWaits,
        Duration checksDeadline,
        Duration callDeadline,
        Duration lockTtl,
        int breakerFailures,
        Duration breakerOpen,
        int forcedRequestExpiryWorkingDays,
        Duration forcedRequestExpiry,
        ZoneId timeZone,
        java.time.Period auditRetention,
        @NotBlank(message = "OFFBOARDING_DATA_SPACE_NAME is not configured") String dataSpaceName,
        @NotBlank(message = "OFFBOARDING_AUTHORITY_NAME is not configured") String authorityName,
        @NotBlank(message = "OFFBOARDING_AUTHORITY_CONTACT is not configured") String authorityContact,
        String idpBaseUrl,
        String catalogueBaseUrl,
        String onboardingBaseUrl,
        String usersrolesBaseUrl,
        String tokenUrl,
        String clientId,
        String clientSecret,
        String exchangeAudience,
        List<String> allowedAgentSuffixes,
        List<String> blockedAddressRanges,
        List<String> ownAddressRanges,
        int agentPort,
        String agentContractPath,
        String agentKeystore,
        String agentKeystorePassword,
        String agentTruststore,
        String agentTruststorePassword,
        int maxParallelCalls,
        long maxBodyBytes,
        String kafkaTopic) {
}
