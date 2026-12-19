package eu.simpl.contract.manager.config;

import eu.simpl.contract.common.outbound.Outbound;
import eu.simpl.contract.common.security.ApiKeys;
import eu.simpl.contract.common.security.Route;
import eu.simpl.contract.common.security.RouteTable;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import javax.sql.DataSource;
import net.javacrumbs.shedlock.core.LockProvider;
import net.javacrumbs.shedlock.provider.jdbctemplate.JdbcTemplateLockProvider;
import net.javacrumbs.shedlock.spring.annotation.EnableSchedulerLock;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Operations, keys and infrastructure beans of the Contract Manager. */
@Configuration
@EnableScheduling
@EnableSchedulerLock(defaultLockAtMostFor = "PT30S")
public class ManagerConfig {
    public static final String BASE = "/contract/v1";
    public static final String CONNECTOR = "connector";
    public static final String UI_BACKEND = "ui-backend";
    public static final String MONITORING = "monitoring";
    public static final String PLAIN = "plain";
    static final String READ = "CONTRACT_READ";
    static final String WRITE = "CONTRACT_WRITE";
    /** 10 MiB file plus room for the multipart envelope. */
    static final long UPLOAD_LIMIT = 10L * 1024 * 1024 + 64 * 1024;

    /** Every operation with its caller (D26, D50) and its media types (D29), in the order RouteTable sees them. */
    public static List<Route> routes() {
        List<Route> all = new ArrayList<>();
        all.addAll(publicRoutes());
        all.addAll(agreementRoutes());
        all.addAll(credentialRoutes());
        all.addAll(usageContractRoutes());
        return List.copyOf(all);
    }

    /** Health, API descriptions and metrics: no credentials. */
    private static List<Route> publicRoutes() {
        return List.of(
                Route.of("GET", "/health", "health#Liveness")
                        .produces("application/vnd.spring-boot.actuator.v3+json")
                        .build(),
                Route.of("GET", "/health/liveness", "health#LivenessProbe")
                        .produces("application/vnd.spring-boot.actuator.v3+json")
                        .build(),
                Route.of("GET", BASE + "/health", "health#Liveness")
                        .produces("application/vnd.spring-boot.actuator.v3+json")
                        .build(),
                Route.of("GET", BASE + "/openapi.yaml", "openapi")
                        .produces("application/yaml")
                        .build(),
                Route.of("GET", BASE + "/asyncapi.yaml", "asyncapi")
                        .produces("application/yaml")
                        .build(),
                Route.of("GET", "/actuator/prometheus", "prometheus")
                        .produces("text/plain", "application/openmetrics-text")
                        .build());
    }

    /** Contract agreement lookups of the connector. */
    private static List<Route> agreementRoutes() {
        return List.of(
                Route.of(
                                "POST",
                                BASE + "/agreements/{contractNegotiationId}/search",
                                "contract#ContractAgreementSearchParams")
                        .apiKey(CONNECTOR)
                        .json(true)
                        .build(),
                Route.of("POST", BASE + "/agreements/search", "contract#ContractAgreementList")
                        .apiKey(CONNECTOR)
                        .json(false)
                        .query("page", "size")
                        .build(),
                Route.of("GET", BASE + "/agreements/{contractAgreementId}", "contract#ContractAgreement")
                        .apiKey(CONNECTOR)
                        .build(),
                Route.of("GET", BASE + "/agreements/{contractAgreementId}/file", "contract#ContractAgreementFile")
                        .apiKey(CONNECTOR)
                        .produces("application/json", "text/plain")
                        .build());
    }

    /** Signature, credential, verification and contract offer operations. */
    private static List<Route> credentialRoutes() {
        return List.of(
                Route.of(
                                "PATCH",
                                BASE + "/agreements/{contractAgreementId}/definitions/{contractDefinitionId}/status",
                                "contract#ContractAgreementSignatureConfirmation")
                        .apiKey(CONNECTOR)
                        .json(true)
                        .build(),
                Route.of(
                                "POST",
                                BASE
                                        + "/credentials/agreements/{contractAgreementId}/definitions/{contractDefinitionId}/create",
                                "contract#CreateContractData")
                        .apiKey(CONNECTOR)
                        .json(true)
                        .build(),
                Route.of(
                                "POST",
                                BASE
                                        + "/credentials/agreements/{contractAgreementId}/definitions/{contractDefinitionId}/issue",
                                "contract#CreateVerifiableCredential")
                        .apiKey(CONNECTOR)
                        .json(false)
                        .build(),
                Route.of("PUT", BASE + "/verifications/{contractNegotiationId}", "contract#verifyCredential")
                        .apiKey(CONNECTOR)
                        .json(true)
                        .build(),
                Route.of("POST", BASE + "/contractOffers/{contractNegotiationId}", "transferContractOfferPresentation")
                        .apiKey(CONNECTOR)
                        .json(true)
                        .build(),
                Route.of("PATCH", BASE + "/contractOffers/{contractNegotiationId}/{operation}", "setContractOfferState")
                        .apiKey(UI_BACKEND)
                        .build());
    }

    /** Usage contracts, lifecycle messages, reporting and document upload. */
    private static List<Route> usageContractRoutes() {
        return List.of(
                Route.of("GET", BASE + "/usageContracts", "listUsageContracts")
                        .bearer(READ, WRITE)
                        .query(
                                "contractNegotiationId",
                                "resourceName",
                                "providerName",
                                "lifecycleStatus",
                                "processStatus",
                                "page",
                                "size")
                        .build(),
                Route.of("GET", BASE + "/usageContracts/{contractNegotiationId}", "getUsageContract")
                        .bearer(READ, WRITE)
                        .build(),
                Route.of("POST", BASE + "/usageContracts/{contractNegotiationId}/actions", "performLifecycleAction")
                        .bearer(WRITE)
                        .json(true)
                        .build(),
                Route.of(
                                "POST",
                                BASE + "/usageContracts/{contractNegotiationId}/lifecycleMessages",
                                "receiveLifecycleMessage")
                        .apiKey(CONNECTOR)
                        .json(true)
                        .build(),
                Route.of("GET", BASE + "/reporting/contractStatistics", "getContractStatistics")
                        .apiKey(MONITORING)
                        .build(),
                Route.of("POST", BASE + "/contractClauseDocuments", "uploadContractClauseDocument")
                        .bearer(WRITE)
                        .multipart(UPLOAD_LIMIT)
                        .build());
    }

    @Bean
    public RouteTable routeTable() {
        return new RouteTable(routes());
    }

    @Bean
    public ApiKeys apiKeys(
            @Value("${app.keys.connector}") String connector,
            @Value("${app.keys.ui-backend}") String uiBackend,
            @Value("${app.keys.monitoring}") String monitoring,
            @Value("${app.keys.plain}") String plain) {
        return new ApiKeys(Map.of(CONNECTOR, connector, UI_BACKEND, uiBackend, MONITORING, monitoring, PLAIN, plain));
    }

    @Bean
    public Outbound outbound(
            @Value("${app.http.connect-timeout}") Duration connect,
            @Value("${app.http.read-timeout}") Duration read,
            @Value("${app.http.breaker-open}") Duration open) {
        return new Outbound(connect, read, open);
    }

    @Bean
    public LockProvider lockProvider(DataSource dataSource) {
        return new JdbcTemplateLockProvider(JdbcTemplateLockProvider.Configuration.builder()
                .withJdbcTemplate(new JdbcTemplate(dataSource))
                .usingDbTime()
                .build());
    }
}
