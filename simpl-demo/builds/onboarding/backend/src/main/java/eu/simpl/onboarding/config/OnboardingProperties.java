package eu.simpl.onboarding.config;

import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Component configuration, bound from environment variables (E6, MACH-07). */
@ConfigurationProperties(prefix = "onboarding")
public record OnboardingProperties(
        int apiPort,
        Duration expiryHourLength,
        Duration expiryJobInterval,
        Duration evaluationTimeout,
        Duration stuckJobInterval,
        Duration retentionPeriod,
        Duration retentionJobInterval,
        Duration accountDeletionJobInterval,
        Duration mailJobInterval,
        int maxRequestsPerApplicant,
        int maxSubmissionsPerRequest,
        long maxDocumentBytes,
        long maxBodyBytes,
        boolean eidasEnabled,
        List<String> validationAllowedHosts,
        List<String> corsAllowedOrigins,
        List<String> tokenAudiences,
        String tokenIssuer,
        String jwkSetUri,
        String uiBaseUrl,
        String mailFrom,
        Dependencies dependencies,
        Keycloak keycloak,
        Eidas eidas) {

    /** Base URLs of the stubbed or real dependencies (E6). */
    public record Dependencies(
            String identityProviderUrl,
            String securityAttributesProviderUrl,
            String usersRolesUrl,
            String tier1AuthUrl,
            String extraTrustedCaFile) {}

    /** Keycloak admin access of the onboarding-be service account (E1, D72). */
    public record Keycloak(
            String clientId,
            String clientSecret,
            String adminUrl,
            String realm,
            String applicantsGroup,
            String applicantRole,
            String notaryRole) {}

    /** eIDAS document verification (D69): PEM file with the certificates of the test trust list. */
    public record Eidas(String trustListFile) {}
}
