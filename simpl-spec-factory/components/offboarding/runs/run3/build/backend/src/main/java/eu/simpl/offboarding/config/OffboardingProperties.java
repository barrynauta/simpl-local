package eu.simpl.offboarding.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.util.Arrays;
import java.util.List;

/** Every duration and limit is configuration (E107); names follow the OFFBOARDING_* environment variables. */
@ConfigurationProperties(prefix = "offboarding")
public record OffboardingProperties(
        int managementPort, String issuer, String jwksUri, String tokenUri, String clientId, String clientSecret,
        String audience, String exchangeAudience, String idpBaseUrl, String catalogueBaseUrl,
        String onboardingBaseUrl, String usersrolesBaseUrl, String agentCa, String agentClientCert,
        String agentClientKey, int agentPort, String agentPath, String allowedAgentSuffixes,
        String blockedAddressRanges, String ownAddressRanges, int maxAgents, Duration callTimeout,
        String retryWaits, Duration checksDeadline, Duration callDeadline, Duration lockTtl, int breakerFailures,
        Duration breakerOpen, int forcedRequestExpiryWorkingDays, Duration forcedRequestExpiry, String timeZone,
        Duration expiryJobInterval, Duration recoveryJobInterval, Duration outboxRelayInterval,
        Duration retentionJobInterval, Duration auditRetention, String dataSpaceName, String authorityName,
        String authorityContact, boolean testClock, String kafkaBootstrap, String kafkaTopic,
        String retentionDbUser, String retentionDbPassword) {

    public List<Duration> retryWaitList() {
        return split(retryWaits).stream().map(Duration::parse).toList();
    }

    public List<String> suffixes() {
        return split(allowedAgentSuffixes);
    }

    public List<String> blockedRanges() {
        List<String> all = new java.util.ArrayList<>(split(blockedAddressRanges));
        all.addAll(split(ownAddressRanges));
        return all;
    }

    static List<String> split(String value) {
        if (value == null || value.isBlank()) {
            return List.of();
        }
        return Arrays.stream(value.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
    }
}
