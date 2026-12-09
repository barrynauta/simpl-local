package eu.europa.ec.simpl.offboarding.config;

import jakarta.validation.constraints.NotBlank;
import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Every duration and limit of decision E107, bound from OFFBOARDING_* environment variables. The three notice values
 * have no default: the service refuses to start without them (OFFB-12/AC11).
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
        String timeZone,
        Duration auditRetention,
        @NotBlank(message = "OFFBOARDING_DATA_SPACE_NAME is not configured") String dataSpaceName,
        @NotBlank(message = "OFFBOARDING_AUTHORITY_NAME is not configured") String authorityName,
        @NotBlank(message = "OFFBOARDING_AUTHORITY_CONTACT is not configured") String authorityContact,
        int maxAgents,
        int maxBodyBytes,
        String idpBaseUrl,
        String catalogueBaseUrl,
        String onboardingBaseUrl,
        String usersrolesBaseUrl,
        int agentPort,
        String allowedAgentSuffixes,
        String blockedAddressRanges,
        String ownAddressRanges,
        String tlsCa,
        String tlsClientCert,
        String tlsClientKey,
        String kafkaTopic,
        boolean testClock,
        String audience,
        String idpAudience) {

    public List<String> allowedSuffixList() {
        return split(allowedAgentSuffixes);
    }

    public List<String> blockedRangeList() {
        return split(blockedAddressRanges);
    }

    public List<String> ownRangeList() {
        return split(ownAddressRanges);
    }

    private static List<String> split(String s) {
        if (s == null || s.isBlank()) {
            return List.of();
        }
        return List.of(s.split(",")).stream()
                .map(String::trim)
                .filter(x -> !x.isEmpty())
                .toList();
    }
}
