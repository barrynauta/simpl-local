package eu.simpl.contract.manager.config;

import static eu.simpl.contract.common.web.Route.BodyKind.JSON;
import static eu.simpl.contract.common.web.Route.BodyKind.MULTIPART;
import static eu.simpl.contract.common.web.Route.BodyKind.NONE;

import eu.simpl.contract.common.config.ServiceRoutes;
import eu.simpl.contract.common.web.Route;
import java.util.List;
import java.util.Set;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;

/** The live operations of the Contract Manager and who may call each (D26, D50). */
@Component
public class ManagerRoutes implements ServiceRoutes {

    public static final String BASE = "/contract/v1";
    public static final String CONNECTOR = "CONNECTOR";
    public static final String UI_BACKEND = "UI_BACKEND";
    public static final String MONITORING = "MONITORING";
    public static final String PLAIN = "PLAIN";

    private static final Set<String> C = Set.of(CONNECTOR);

    @Override
    public String basePath() {
        return BASE;
    }

    @Override
    public List<Route> routes() {
        return List.of(
                Route.key("POST", BASE + "/agreements/{contractNegotiationId}/search", "existenceCheck", C, JSON),
                Route.key("POST", BASE + "/agreements/search", "billingSearch", C, JSON),
                Route.key("GET", BASE + "/agreements/{contractAgreementId}", "getAgreement", C, NONE),
                Route.key("GET", BASE + "/agreements/{contractAgreementId}/file", "getAgreementFile", C, NONE)
                        .withProduces(List.of(MediaType.APPLICATION_JSON, MediaType.TEXT_PLAIN)),
                Route.key(
                        "PATCH",
                        BASE + "/agreements/{contractAgreementId}/definitions/{contractDefinitionId}/status",
                        "updateEstablishmentStatus",
                        C,
                        JSON),
                Route.key(
                        "POST",
                        BASE
                                + "/credentials/agreements/{contractAgreementId}/definitions/{contractDefinitionId}/create",
                        "createOffer",
                        C,
                        JSON),
                Route.key(
                        "POST",
                        BASE + "/credentials/agreements/{contractAgreementId}/definitions/{contractDefinitionId}/issue",
                        "providerSigning",
                        C,
                        JSON),
                Route.key("PUT", BASE + "/verifications/{contractNegotiationId}", "verifyCredential", C, JSON),
                Route.key("POST", BASE + "/contractOffers/{contractNegotiationId}", "receiveOffer", C, JSON),
                Route.key(
                        "PATCH",
                        BASE + "/contractOffers/{contractNegotiationId}/{operation}",
                        "decideOffer",
                        Set.of(UI_BACKEND),
                        NONE),
                Route.key(
                        "POST",
                        BASE + "/usageContracts/{contractNegotiationId}/lifecycleMessages",
                        "receiveLifecycleMessage",
                        C,
                        JSON),
                Route.key(
                        "GET", BASE + "/reporting/contractStatistics", "contractStatistics", Set.of(MONITORING), NONE),
                Route.user("GET", BASE + "/usageContracts", "listUsageContracts", Route.Access.USER_READ, NONE),
                Route.user(
                        "GET",
                        BASE + "/usageContracts/{contractNegotiationId}",
                        "getUsageContract",
                        Route.Access.USER_READ,
                        NONE),
                Route.user(
                        "POST",
                        BASE + "/usageContracts/{contractNegotiationId}/actions",
                        "lifecycleAction",
                        Route.Access.USER_WRITE,
                        JSON),
                Route.user(
                                "POST",
                                BASE + "/contractClauseDocuments",
                                "uploadContractClauseDocument",
                                Route.Access.USER_WRITE,
                                MULTIPART)
                        .withMaxBody(11L * 1024 * 1024),
                Route.key("GET", BASE + "/openapi.yaml", "openapi", Set.of(CONNECTOR, UI_BACKEND, MONITORING), NONE)
                        .withProduces(List.of()),
                Route.key("GET", "/actuator/prometheus", "metrics", Set.of(MONITORING), NONE)
                        .withProduces(List.of()));
    }
}
