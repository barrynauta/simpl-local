package eu.simpl.offboarding.config;

import java.time.Duration;
import java.time.Period;
import java.time.ZoneId;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Configuration of the Offboarding service; every duration and limit is an environment variable (E107). */
@ConfigurationProperties("offboarding")
public record OffboardingProperties(
        String idpBaseUrl, String catalogueBaseUrl, String onboardingBaseUrl, String usersrolesBaseUrl,
        String tokenUrl, String clientId, String clientSecret, String issuer, String audience, String idpAudience,
        Duration callTimeout, List<Duration> retryWaits, Duration checksDeadline, Duration callDeadline, Duration lockTtl,
        int breakerFailures, Duration breakerOpen, int maxAgents,
        int forcedRequestExpiryWorkingDays, Duration forcedRequestExpiry, String timeZone,
        Duration expiryJobInterval, Duration recoveryJobInterval, Duration outboxRelayInterval, Duration retentionJobInterval,
        String auditRetention, String dataSpaceName, String authorityName, String authorityContact,
        List<String> allowedAgentSuffixes, List<String> blockedAddressRanges, List<String> ownAddressRanges,
        String agentPath, int maxBodyBytes, boolean testClock, String kafkaTopic,
        String retentionDbUser, String retentionDbPassword) {

    public OffboardingProperties {
        retryWaits = retryWaits == null ? List.of() : List.copyOf(retryWaits);
        allowedAgentSuffixes = allowedAgentSuffixes == null ? List.of() : List.copyOf(allowedAgentSuffixes);
        blockedAddressRanges = blockedAddressRanges == null ? List.of() : List.copyOf(blockedAddressRanges);
        ownAddressRanges = ownAddressRanges == null ? List.of() : List.copyOf(ownAddressRanges);
    }

    public ZoneId zone() {
        return ZoneId.of(timeZone);
    }

    /** P10Y style periods and PT style durations are both accepted. */
    public Period retentionPeriod() {
        String value = auditRetention == null || auditRetention.isBlank() ? "P10Y" : auditRetention.trim();
        if (value.contains("T")) {
            return Period.ofDays((int) Duration.parse(value).toDays());
        }
        return Period.parse(value);
    }
}
