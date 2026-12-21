package eu.simpl.contract.manager.config;

import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Configuration of the Contract Manager, all from environment variables (E1, E3, E5, E9). */
@ConfigurationProperties("cm")
public record CmProperties(
        String participantId,
        String connectorUrl,
        String vcIssuerUrl,
        String signerUrl,
        String walletUrl,
        String counterpartyUrl,
        String counterpartyApiKey,
        String consentUrl,
        String consentUiUrl,
        String participantDirectoryUrl,
        String contractUiUrl,
        String uiApiKey,
        String apiKeyConnector,
        String apiKeyUiBackend,
        String apiKeyMonitoring,
        String apiKeyPlain,
        List<String> trustedIssuers,
        Duration connectTimeout,
        Duration readTimeout,
        Duration circuitOpen,
        List<Duration> retryBackoff,
        Duration acceptMarkerAge,
        Duration establishmentTimeout,
        Duration lockAtMostFor,
        String notificationTopic,
        String documentBucket) {}
