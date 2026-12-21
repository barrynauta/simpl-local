package eu.simpl.contract.ui.config;

import static eu.simpl.contract.common.web.Route.BodyKind.JSON;
import static eu.simpl.contract.common.web.Route.BodyKind.NONE;

import eu.simpl.contract.common.config.ServiceRoutes;
import eu.simpl.contract.common.web.Route;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Component;

/** The live operations of the Contract UI backend (D26, D36 item 12, D50). */
@Component
public class UiRoutes implements ServiceRoutes {

    public static final String BASE = "/contract-ui/v1";
    public static final String CONTRACT_MANAGER = "CONTRACT_MANAGER";
    public static final String MONITORING = "MONITORING";

    @Override
    public String basePath() {
        return BASE;
    }

    @Override
    public List<Route> routes() {
        return List.of(
                Route.user("GET", BASE + "/contractOffers", "getAllContractOffers", Route.Access.USER_READ, NONE),
                Route.user(
                        "GET",
                        BASE + "/contractOffers/{contractNegotiationId}",
                        "getContractOffer",
                        Route.Access.USER_READ,
                        NONE),
                Route.key(
                        "POST",
                        BASE + "/contractOffers/{contractNegotiationId}",
                        "createContractOfferPresentation",
                        Set.of(CONTRACT_MANAGER),
                        JSON),
                Route.user(
                        "PATCH",
                        BASE + "/contractOffers/{contractNegotiationId}/{operation}",
                        "setContractOfferState",
                        Route.Access.USER_WRITE,
                        NONE),
                Route.key("GET", BASE + "/openapi.yaml", "openapi", Set.of(CONTRACT_MANAGER, MONITORING), NONE)
                        .withProduces(List.of()),
                Route.key("GET", "/actuator/prometheus", "metrics", Set.of(MONITORING), NONE)
                        .withProduces(List.of()));
    }
}
