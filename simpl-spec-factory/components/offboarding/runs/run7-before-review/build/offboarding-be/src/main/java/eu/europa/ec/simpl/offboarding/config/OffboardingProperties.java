package eu.europa.ec.simpl.offboarding.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import java.time.Period;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/** Every duration and limit of E107, set by environment variables in application.yaml. */
@Validated
@ConfigurationProperties("offboarding")
public record OffboardingProperties(
        @NotNull Duration callTimeout,
        @NotEmpty List<Duration> retryWaits,
        @NotNull Duration checksDeadline,
        @NotNull Duration callDeadline,
        @NotNull Duration lockTtl,
        int breakerFailures,
        @NotNull Duration breakerOpen,
        int forcedRequestExpiryWorkingDays,
        Duration forcedRequestExpiry,
        @NotBlank String timeZone,
        @NotNull Period auditRetention,
        @NotBlank String dataSpaceName,
        @NotBlank String authorityName,
        @NotBlank String authorityContact,
        int maxAgents,
        int maxBodyBytes,
        int maxResponseBytes,
        boolean testClock,
        @NotNull Neighbours neighbours,
        @NotNull AgentTls agents,
        @NotNull Tokens tokens,
        @NotBlank String kafkaTopic) {

    /** Base URLs of the neighbours (E102). */
    public record Neighbours(
            @NotBlank String idpBaseUrl,
            @NotBlank String catalogueBaseUrl,
            @NotBlank String onboardingBaseUrl,
            @NotBlank String usersrolesBaseUrl) {}

    /** mTLS material and the outbound address rules for participant agents (AD-25, E103). */
    public record AgentTls(
            @NotBlank String clientCert,
            @NotBlank String clientKey,
            @NotBlank String ca,
            @NotEmpty List<String> allowedSuffixes,
            List<String> blockedRanges,
            List<String> ownRanges,
            int port,
            @NotBlank String path) {}

    /** The Offboarding service's own client and the token exchange (E101, O6). */
    public record Tokens(
            @NotBlank String tokenUri,
            @NotBlank String clientId,
            @NotBlank String clientSecret,
            @NotBlank String exchangeAudience) {}
}
