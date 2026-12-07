package eu.simpl.offboarding.config;

import java.time.Duration;
import java.time.ZoneId;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Every duration and limit of E107, Q103 and AD-25 as configuration. Values come from environment variables
 * (application.yaml maps the names). The three e-mail values are mandatory (OFFB-12 AC11).
 */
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
        int maxAgents,
        int maxBodyBytes,
        String dataSpaceName,
        String authorityName,
        String authorityContact,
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
        String contractPath,
        String kafkaBootstrap,
        String kafkaTopic) {

    public OffboardingProperties {
        requireValue("OFFBOARDING_DATA_SPACE_NAME", dataSpaceName);
        requireValue("OFFBOARDING_AUTHORITY_NAME", authorityName);
        requireValue("OFFBOARDING_AUTHORITY_CONTACT", authorityContact);
        if (allowedAgentSuffixes == null || allowedAgentSuffixes.stream().allMatch(String::isBlank)) {
            throw new IllegalStateException("Missing configuration value OFFBOARDING_ALLOWED_AGENT_SUFFIXES");
        }
        retryWaits = retryWaits == null ? List.of() : List.copyOf(retryWaits);
        blockedAddressRanges = blockedAddressRanges == null ? List.of() : List.copyOf(blockedAddressRanges);
        ownAddressRanges = ownAddressRanges == null ? List.of() : List.copyOf(ownAddressRanges);
        allowedAgentSuffixes = List.copyOf(allowedAgentSuffixes);
    }

    private static void requireValue(String name, String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Missing configuration value " + name);
        }
    }

    public ZoneId zone() {
        return ZoneId.of(timeZone);
    }
}
