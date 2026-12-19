package eu.simpl.contract.manager.config;

import java.time.Duration;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Configuration from environment variables only (MACH-07, NFR-11, E5, E9). */
@Component
public class Settings {
    public final String participantId;
    public final Set<String> trustedIssuers;
    public final String connectorUrl;
    public final String vcIssuerUrl;
    public final String signerUrl;
    public final String walletUrl;
    public final String counterpartyUrl;
    public final String counterpartyApiKey;
    public final String consentUrl;
    public final String consentUiUrl;
    public final String participantDirectoryUrl;
    public final String uiBackendUrl;
    public final String uiApiKey;
    public final Duration establishmentTimeout;
    public final long clockSkewSeconds;
    public final long decisionMarkerSeconds;
    public final Duration retryBase;
    public final String notificationTopic;

    public Settings(
            @Value("${app.participant-id}") String participantId,
            @Value("${app.trusted-issuers}") String trustedIssuers,
            @Value("${app.urls.connector}") String connectorUrl,
            @Value("${app.urls.vc-issuer}") String vcIssuerUrl,
            @Value("${app.urls.signer}") String signerUrl,
            @Value("${app.urls.wallet}") String walletUrl,
            @Value("${app.urls.counterparty}") String counterpartyUrl,
            @Value("${app.counterparty-api-key}") String counterpartyApiKey,
            @Value("${app.urls.consent}") String consentUrl,
            @Value("${app.urls.consent-ui}") String consentUiUrl,
            @Value("${app.urls.participants}") String participantDirectoryUrl,
            @Value("${app.urls.ui-backend}") String uiBackendUrl,
            @Value("${app.ui-api-key}") String uiApiKey,
            @Value("${app.establishment-timeout}") Duration establishmentTimeout,
            @Value("${app.clock-skew-seconds}") long clockSkewSeconds,
            @Value("${app.decision-marker-seconds}") long decisionMarkerSeconds,
            @Value("${app.retry-base}") Duration retryBase,
            @Value("${app.notification-topic}") String notificationTopic) {
        this.participantId = participantId;
        this.trustedIssuers = Arrays.stream(trustedIssuers.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toUnmodifiableSet());
        this.connectorUrl = strip(connectorUrl);
        this.vcIssuerUrl = strip(vcIssuerUrl);
        this.signerUrl = strip(signerUrl);
        this.walletUrl = strip(walletUrl);
        this.counterpartyUrl = strip(counterpartyUrl);
        this.counterpartyApiKey = counterpartyApiKey;
        this.consentUrl = strip(consentUrl);
        this.consentUiUrl = strip(consentUiUrl);
        this.participantDirectoryUrl = strip(participantDirectoryUrl);
        this.uiBackendUrl = strip(uiBackendUrl);
        this.uiApiKey = uiApiKey;
        this.establishmentTimeout = establishmentTimeout;
        this.clockSkewSeconds = clockSkewSeconds;
        this.decisionMarkerSeconds = decisionMarkerSeconds;
        this.retryBase = retryBase;
        this.notificationTopic = notificationTopic;
    }

    static String strip(String url) {
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }
}
