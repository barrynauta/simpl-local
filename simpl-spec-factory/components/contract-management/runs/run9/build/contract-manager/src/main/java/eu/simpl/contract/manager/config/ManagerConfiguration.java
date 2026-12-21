package eu.simpl.contract.manager.config;

import eu.simpl.contract.common.client.NeighbourClient;
import eu.simpl.contract.common.client.NeighbourClientFactory;
import eu.simpl.contract.common.security.ApiKeyRegistry;
import eu.simpl.contract.common.security.JwtTokenAuthenticator;
import eu.simpl.contract.common.security.TokenAuthenticator;
import eu.simpl.contract.manager.service.Neighbours;
import java.time.Clock;
import java.time.Duration;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

/** Beans of the Contract Manager. */
@Configuration
public class ManagerConfiguration {

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    public ApiKeyRegistry apiKeyRegistry(
            @Value("${CM_API_KEY_CONNECTOR:}") String connector,
            @Value("${CM_API_KEY_UI_BACKEND:}") String uiBackend,
            @Value("${CM_API_KEY_MONITORING:}") String monitoring,
            @Value("${CM_API_KEY_PLAIN:}") String plain,
            @Value("${UI_API_KEY:}") String outgoingUiKey,
            @Value("${COUNTERPARTY_API_KEY:}") String counterpartyKey) {
        Map<String, String> keys = new LinkedHashMap<>();
        keys.put(ManagerRoutes.CONNECTOR, connector);
        keys.put(ManagerRoutes.UI_BACKEND, uiBackend);
        keys.put(ManagerRoutes.MONITORING, monitoring);
        keys.put(ManagerRoutes.PLAIN, plain);
        ApiKeyRegistry registry = new ApiKeyRegistry(keys);
        checkCounterpartyKey(registry, counterpartyKey, outgoingUiKey);
        return registry;
    }

    /** D65: no start without an own counter-party key, or with one equal to an inbound key. */
    static void checkCounterpartyKey(ApiKeyRegistry inbound, String counterpartyKey, String uiKey) {
        if (counterpartyKey == null || counterpartyKey.isBlank()) {
            throw new IllegalStateException("COUNTERPARTY_API_KEY is required (D65)");
        }
        if (inbound.contains(counterpartyKey) || counterpartyKey.equals(uiKey)) {
            throw new IllegalStateException("COUNTERPARTY_API_KEY must differ from every inbound key (D65)");
        }
    }

    @Bean
    public TokenAuthenticator tokenAuthenticator(
            @Value("${JWT_JWKS_URI}") String jwks,
            @Value("${JWT_ISSUER}") String issuer,
            @Value("${JWT_AUDIENCE:contract-manager}") String audience) {
        return JwtTokenAuthenticator.forRealm(jwks, issuer, audience);
    }

    @Bean
    public ManagerSettings managerSettings(
            @Value("${PARTICIPANT_ID}") String participantId,
            @Value("${TRUSTED_ISSUERS:}") String trustedIssuers,
            @Value("${ESTABLISHMENT_TIMEOUT:P8D}") Duration establishmentTimeout,
            @Value("${CONSENT_UI_URL}") String consentUiUrl,
            @Value("${NOTIFICATION_TOPIC:notifications}") String topic) {
        Set<String> issuers = Arrays.stream(trustedIssuers.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toUnmodifiableSet());
        return new ManagerSettings(
                participantId, issuers, establishmentTimeout, Duration.ofSeconds(60), consentUiUrl, topic);
    }

    @Bean
    public Neighbours neighbours(
            NeighbourClientFactory factory,
            @Value("${READ_TIMEOUT:PT5S}") Duration readTimeout,
            @Value("${CONNECTOR_URL}") String connector,
            @Value("${VC_ISSUER_URL}") String vcIssuer,
            @Value("${SIGNER_URL}") String signer,
            @Value("${WALLET_URL}") String wallet,
            @Value("${COUNTERPARTY_URL}") String counterparty,
            @Value("${COUNTERPARTY_API_KEY}") String counterpartyKey,
            @Value("${CONSENT_URL}") String consent,
            @Value("${PARTICIPANT_DIRECTORY_URL}") String participants,
            @Value("${CONTRACT_UI_URL}") String contractUi,
            @Value("${UI_API_KEY}") String uiKey) {
        Map<String, String> none = Map.of();
        NeighbourClient ui = factory.create("contract-ui", contractUi, readTimeout, Map.of("X-Api-Key", uiKey));
        return new Neighbours(
                factory.create("connector", connector, readTimeout, none),
                factory.create("vc-issuer", vcIssuer, readTimeout, none),
                factory.create("signer", signer, readTimeout, none),
                factory.create("wallet", wallet, readTimeout, none),
                factory.create("counterparty", counterparty, readTimeout, Map.of("X-Api-Key", counterpartyKey)),
                factory.create("consent", consent, readTimeout, none),
                factory.create("participants", participants, readTimeout, none),
                ui);
    }

    @Bean
    public NewTopic notificationTopic(@Value("${NOTIFICATION_TOPIC:notifications}") String topic) {
        return TopicBuilder.name(topic).partitions(1).replicas(1).build();
    }
}
