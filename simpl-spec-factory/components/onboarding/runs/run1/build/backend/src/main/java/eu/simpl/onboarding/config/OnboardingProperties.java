package eu.simpl.onboarding.config;

import java.time.Duration;
import java.util.Arrays;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Configuration from the environment (decision E6, rule MACH-07). Environment variables such as
 * ONBOARDING_EXPIRY_HOUR_LENGTH bind through relaxed binding to these properties.
 */
@ConfigurationProperties(prefix = "onboarding")
public record OnboardingProperties(
        @DefaultValue("PT1H") Duration expiryHourLength,
        @DefaultValue("PT5M") Duration expiryJobInterval,
        @DefaultValue("PT15M") Duration evaluationTimeout,
        @DefaultValue("PT5M") Duration stuckJobInterval,
        @DefaultValue("P30D") Duration retentionPeriod,
        @DefaultValue("PT1H") Duration retentionJobInterval,
        @DefaultValue("PT1M") Duration accountDeletionJobInterval,
        @DefaultValue("10") int maxRequestsPerApplicant,
        @DefaultValue("20") int maxSubmissionsPerRequest,
        @DefaultValue("10485760") long maxDocumentBytes,
        @DefaultValue("15728640") long maxBodyBytes,
        @DefaultValue("true") boolean eidasEnabled,
        @DefaultValue("") String validationAllowedHosts,
        @DefaultValue("") String validationTargetOverrides,
        @DefaultValue("") String corsAllowedOrigins,
        @DefaultValue("http://localhost:4633") String uiBaseUrl,
        @DefaultValue("onboarding@simpl.local") String mailFrom,
        @DefaultValue("onboarding-be") String tokenAudiences,
        Integrations integrations) {

    /** Base URLs and credentials of the dependencies (decision E6); secrets come from the environment only. */
    public record Integrations(
            @DefaultValue("http://localhost:8090/idp") String identityProviderUrl,
            @DefaultValue("http://localhost:8090/sap") String securityAttributesProviderUrl,
            @DefaultValue("http://localhost:8090/usersroles") String usersRolesUrl,
            @DefaultValue("http://localhost:8090/t1auth") String tier1AuthUrl,
            @DefaultValue("http://localhost:8180") String keycloakUrl,
            @DefaultValue("simpl") String keycloakRealm,
            @DefaultValue("onboarding-be") String keycloakClientId,
            @DefaultValue("") String keycloakClientSecret) {}

    public Set<String> allowedValidationHosts() {
        return splitLower(validationAllowedHosts);
    }

    public Set<String> allowedAudiences() {
        return Arrays.stream(tokenAudiences.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toUnmodifiableSet());
    }

    public Set<String> corsOrigins() {
        return Arrays.stream(corsAllowedOrigins.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toUnmodifiableSet());
    }

    /** host=baseUrl pairs used only in test environments to route an allow-listed host to a stub (see BUILD-LOG). */
    public Map<String, String> validationOverrides() {
        return Arrays.stream(validationTargetOverrides.split(","))
                .map(String::trim)
                .filter(s -> s.contains("="))
                .collect(Collectors.toUnmodifiableMap(
                        s -> s.substring(0, s.indexOf('=')).trim().toLowerCase(Locale.ROOT),
                        s -> s.substring(s.indexOf('=') + 1).trim(),
                        (a, b) -> a));
    }

    private static Set<String> splitLower(String value) {
        return Arrays.stream(value.split(","))
                .map(s -> s.trim().toLowerCase(Locale.ROOT))
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toUnmodifiableSet());
    }
}
