package eu.simpl.contract.manager.config;

import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Settings of the Contract Manager, all from environment variables (MACH-07, E3, E5, E6, E9).
 *
 * @param keys inbound API keys
 * @param uiApiKey key this service sends to the UI backend (UI_API_KEY)
 * @param counterpartyApiKey key of the counter-party channel (D65)
 * @param participantId own participant id, sent as senderId (D44)
 * @param urls neighbour base URLs
 * @param trustedIssuers trusted issuer DIDs (D17)
 * @param clockSkew validity tolerance (D17)
 * @param establishmentTimeout establishment timeout (D41)
 * @param acceptMarkerSeconds age after which an accept marker is ignored (D42)
 * @param notificationTopic Kafka topic (D20)
 * @param documents object storage settings (D25)
 * @param tasks background task settings
 */
@ConfigurationProperties("contract")
public record ManagerProperties(
        Keys keys,
        String uiApiKey,
        String counterpartyApiKey,
        String participantId,
        Urls urls,
        List<String> trustedIssuers,
        Duration clockSkew,
        Duration establishmentTimeout,
        long acceptMarkerSeconds,
        String notificationTopic,
        Documents documents,
        Tasks tasks) {

    /**
     * Inbound API keys (E3, D50).
     *
     * @param connector connector and counter-party stand-in
     * @param uiBackend Contract UI backend
     * @param monitoring Logging and Monitoring, scope statistics
     * @param plain no scope
     */
    public record Keys(String connector, String uiBackend, String monitoring, String plain) {}

    /**
     * Neighbour base URLs (E6).
     *
     * @param connector connector
     * @param vcIssuer VC Issuer
     * @param signer Signer Service
     * @param wallet wallet
     * @param counterparty counter-party
     * @param consent Consent Management
     * @param consentUi Consent Management UI
     * @param participants participant directory
     * @param contractUi Contract UI backend including its base path
     */
    public record Urls(
            String connector,
            String vcIssuer,
            String signer,
            String wallet,
            String counterparty,
            String consent,
            String consentUi,
            String participants,
            String contractUi) {}

    /**
     * Object storage (E4).
     *
     * @param endpoint S3 endpoint
     * @param accessKey access key
     * @param secretKey secret key
     * @param bucket bucket
     */
    public record Documents(String endpoint, String accessKey, String secretKey, String bucket) {}

    /**
     * Background tasks.
     *
     * @param batch tasks claimed per poll
     * @param lease claim lease
     * @param workers worker threads
     */
    public record Tasks(int batch, Duration lease, int workers) {}
}
