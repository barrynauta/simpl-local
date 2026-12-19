package eu.simpl.contract.manager.config;

import eu.simpl.contract.common.Access;
import eu.simpl.contract.common.ApiKeys;
import eu.simpl.contract.common.BodyKind;
import eu.simpl.contract.common.CircuitBreakers;
import eu.simpl.contract.common.HealthController;
import eu.simpl.contract.common.Neighbour;
import eu.simpl.contract.common.Route;
import eu.simpl.contract.common.SchedulerLock;
import java.time.Clock;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import javax.sql.DataSource;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;

/** Routes, keys, neighbours and executors of the Contract Manager. */
@Configuration
@EnableConfigurationProperties(ManagerProperties.class)
public class ManagerConfiguration {

    public static final String BASE = "/contract/v1";
    public static final String CONNECTOR = "connector";
    public static final String UI_BACKEND = "uiBackend";
    public static final String MONITORING = "monitoring";
    public static final String PLAIN = "plain";
    private static final long UPLOAD_LIMIT = 10L * 1024 * 1024 + 64 * 1024;

    /** Every live operation of the decided contract (D36, D57) with its caller (D26, D50). */
    @Bean
    public List<Route> routes() {
        MediaType actuator = MediaType.parseMediaType(HealthController.MEDIA_TYPE);
        return List.of(
                Route.of("GET", "/health", "health#Liveness", Access.PUBLIC, BodyKind.NONE)
                        .produces(actuator, MediaType.APPLICATION_JSON),
                Route.of("GET", BASE + "/health", "health#Liveness", Access.PUBLIC, BodyKind.NONE)
                        .produces(actuator, MediaType.APPLICATION_JSON),
                Route.of("GET", "/actuator/prometheus", "metrics", Access.PUBLIC, BodyKind.NONE)
                        .produces(MediaType.ALL),
                Route.of("GET", BASE + "/openapi.yaml", "openapi", Access.PUBLIC, BodyKind.NONE)
                        .produces(MediaType.ALL),
                Route.of("GET", BASE + "/asyncapi.yaml", "asyncapi", Access.PUBLIC, BodyKind.NONE)
                        .produces(MediaType.ALL),
                key(
                        "POST",
                        "/agreements/{contractNegotiationId}/search",
                        "contract#ContractAgreementSearchParams",
                        BodyKind.JSON_REQUIRED),
                key("POST", "/agreements/search", "contract#ContractAgreementList", BodyKind.JSON_OPTIONAL)
                        .query("page", "size"),
                key("GET", "/agreements/{contractAgreementId}", "contract#ContractAgreement", BodyKind.NONE),
                key("GET", "/agreements/{contractAgreementId}/file", "contract#ContractAgreementFile", BodyKind.NONE)
                        .produces(MediaType.APPLICATION_JSON, MediaType.TEXT_PLAIN),
                key(
                        "PATCH",
                        "/agreements/{contractAgreementId}/definitions/{contractDefinitionId}/status",
                        "contract#ContractAgreementSignatureConfirmation",
                        BodyKind.JSON_REQUIRED),
                key(
                        "POST",
                        "/credentials/agreements/{contractAgreementId}/definitions/{contractDefinitionId}/create",
                        "contract#CreateContractData",
                        BodyKind.JSON_REQUIRED),
                key(
                        "POST",
                        "/credentials/agreements/{contractAgreementId}/definitions/{contractDefinitionId}/issue",
                        "contract#CreateVerifiableCredential",
                        BodyKind.JSON_OPTIONAL),
                key(
                        "PUT",
                        "/verifications/{contractNegotiationId}",
                        "contract#verifyCredential",
                        BodyKind.JSON_REQUIRED),
                key(
                        "POST",
                        "/contractOffers/{contractNegotiationId}",
                        "transferContractOfferPresentation",
                        BodyKind.JSON_REQUIRED),
                Route.of(
                                "PATCH",
                                BASE + "/contractOffers/{contractNegotiationId}/{operation}",
                                "setContractOfferState",
                                Access.KEY,
                                BodyKind.NONE)
                        .keys(UI_BACKEND),
                key(
                        "POST",
                        "/usageContracts/{contractNegotiationId}/lifecycleMessages",
                        "receiveLifecycleMessage",
                        BodyKind.JSON_REQUIRED),
                Route.of("GET", BASE + "/usageContracts", "listUsageContracts", Access.READ, BodyKind.NONE)
                        .query(
                                "contractNegotiationId",
                                "resourceName",
                                "providerName",
                                "lifecycleStatus",
                                "processStatus",
                                "page",
                                "size"),
                Route.of(
                        "GET",
                        BASE + "/usageContracts/{contractNegotiationId}",
                        "getUsageContract",
                        Access.READ,
                        BodyKind.NONE),
                Route.of(
                        "POST",
                        BASE + "/usageContracts/{contractNegotiationId}/actions",
                        "performLifecycleAction",
                        Access.WRITE,
                        BodyKind.JSON_REQUIRED),
                Route.of(
                                "GET",
                                BASE + "/reporting/contractStatistics",
                                "getContractStatistics",
                                Access.KEY,
                                BodyKind.NONE)
                        .keys(MONITORING),
                Route.of(
                                "POST",
                                BASE + "/contractClauseDocuments",
                                "uploadContractClauseDocument",
                                Access.WRITE,
                                BodyKind.MULTIPART)
                        .maxBody(UPLOAD_LIMIT));
    }

    private static Route key(String method, String path, String operationId, BodyKind body) {
        return Route.of(method, BASE + path, operationId, Access.KEY, body).keys(CONNECTOR);
    }

    @Bean
    public ApiKeys apiKeys(ManagerProperties properties) {
        Map<String, String> keys = new LinkedHashMap<>();
        keys.put(CONNECTOR, properties.keys().connector());
        keys.put(UI_BACKEND, properties.keys().uiBackend());
        keys.put(MONITORING, properties.keys().monitoring());
        keys.put(PLAIN, properties.keys().plain());
        return new ApiKeys(keys);
    }

    /**
     * Refuses to start without an own counter-party key, or with one equal to an inbound key (D65, SEC-X01).
     *
     * @param properties settings
     * @param apiKeys inbound keys
     * @return the checked key
     */
    @Bean
    public CounterpartyKey counterpartyKey(ManagerProperties properties, ApiKeys apiKeys) {
        String key = properties.counterpartyApiKey();
        if (key == null || key.isBlank()) {
            throw new IllegalStateException("COUNTERPARTY_API_KEY is required (D65)");
        }
        if (apiKeys.contains(key) || key.equals(properties.uiApiKey())) {
            throw new IllegalStateException("COUNTERPARTY_API_KEY must differ from every inbound key (D65)");
        }
        return new CounterpartyKey(key);
    }

    @Bean
    public Neighbours neighbours(ManagerProperties properties, RestClient.Builder builder, CircuitBreakers breakers) {
        RestClient client = builder.build();
        ManagerProperties.Urls urls = properties.urls();
        return new Neighbours(
                new Neighbour("connector", urls.connector(), client, breakers),
                new Neighbour("vcIssuer", urls.vcIssuer(), client, breakers),
                new Neighbour("signer", urls.signer(), client, breakers),
                new Neighbour("wallet", urls.wallet(), client, breakers),
                new Neighbour("counterparty", urls.counterparty(), client, breakers),
                new Neighbour("consent", urls.consent(), client, breakers),
                new Neighbour("participants", urls.participants(), client, breakers),
                new Neighbour("contractUi", urls.contractUi(), client, breakers));
    }

    /** MinIO client with short timeouts (D32). */
    @Bean
    public io.minio.MinioClient minioClient(ManagerProperties properties) {
        io.minio.MinioClient client = io.minio.MinioClient.builder()
                .endpoint(properties.documents().endpoint())
                .credentials(
                        properties.documents().accessKey(),
                        properties.documents().secretKey())
                .build();
        client.setTimeout(2_000, 10_000, 10_000);
        return client;
    }

    /** The notification topic (D20, D51); created when missing, owned by the Notification Service. */
    @Bean
    public org.apache.kafka.clients.admin.NewTopic notificationTopic(ManagerProperties properties) {
        return org.springframework.kafka.config.TopicBuilder.name(properties.notificationTopic())
                .partitions(1)
                .replicas(1)
                .build();
    }

    @Bean
    public SchedulerLock schedulerLock(DataSource dataSource) {
        return new SchedulerLock(dataSource);
    }

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

    /** Bounded worker pool of the background tasks (Q3). */
    @Bean(destroyMethod = "shutdown")
    public ExecutorService taskExecutor(ManagerProperties properties) {
        int workers = Math.max(1, properties.tasks().workers());
        return new ThreadPoolExecutor(
                workers,
                workers,
                60,
                TimeUnit.SECONDS,
                new ArrayBlockingQueue<>(500),
                new ThreadPoolExecutor.CallerRunsPolicy());
    }
}
