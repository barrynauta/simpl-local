package eu.europa.ec.simpl.offboarding.config;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import java.time.Period;
import java.time.ZoneId;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Configuration of the Offboarding service (E107). Every duration and limit comes from the environment
 * (OFFBOARDING_*); the three notice values have no default, so the service refuses to start without them
 * (OFFB-12/AC11, MACH-07).
 */
@Validated
@ConfigurationProperties(prefix = "offboarding")
public record OffboardingProperties(
        @NotNull Duration callTimeout,
        @NotEmpty List<Duration> retryWaits,
        @NotNull Duration checksDeadline,
        @NotNull Duration callDeadline,
        @NotNull Duration lockTtl,
        @Min(1) int breakerFailures,
        @NotNull Duration breakerOpen,
        @Min(1) int forcedRequestExpiryWorkingDays,
        Duration forcedRequestExpiry,
        @NotNull ZoneId timeZone,
        @NotNull Period auditRetention,
        @NotBlank String dataSpaceName,
        @NotBlank String authorityName,
        @NotBlank String authorityContact,
        @NotBlank String idpBaseUrl,
        @NotBlank String catalogueBaseUrl,
        @NotBlank String onboardingBaseUrl,
        @NotBlank String usersrolesBaseUrl,
        @NotEmpty List<String> allowedAgentSuffixes,
        List<String> blockedAddressRanges,
        List<String> ownAddressRanges,
        @Min(1) @Max(100) int maxAgents,
        @Min(1) int agentPort,
        @NotBlank String agentContractPath,
        @Min(1024) int maxBodyBytes,
        boolean testClock,
        @NotBlank String tokenUri,
        @NotBlank String clientId,
        @NotBlank String clientSecret,
        @NotBlank String exchangeAudience,
        @NotBlank String requiredAudience,
        @NotBlank String requiredRole,
        @NotNull Duration jobLockAtMostFor,
        @Min(1) int recoveryPageSize,
        @Min(1) int relayBatchSize) {

    public List<String> allBlockedRanges() {
        return java.util.stream.Stream.concat(
                        blockedAddressRanges == null ? java.util.stream.Stream.empty() : blockedAddressRanges.stream(),
                        ownAddressRanges == null ? java.util.stream.Stream.empty() : ownAddressRanges.stream())
                .toList();
    }
}
