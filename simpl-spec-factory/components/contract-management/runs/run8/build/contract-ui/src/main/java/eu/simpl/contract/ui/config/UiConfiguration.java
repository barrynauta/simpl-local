package eu.simpl.contract.ui.config;

import eu.simpl.contract.common.Access;
import eu.simpl.contract.common.ApiKeys;
import eu.simpl.contract.common.BodyKind;
import eu.simpl.contract.common.CircuitBreakers;
import eu.simpl.contract.common.HealthController;
import eu.simpl.contract.common.Neighbour;
import eu.simpl.contract.common.Route;
import eu.simpl.contract.common.SchedulerLock;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import javax.sql.DataSource;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;

/** Routes, keys and the Contract Manager neighbour of the UI backend. */
@Configuration
@EnableConfigurationProperties(UiProperties.class)
public class UiConfiguration {

    public static final String BASE = "/contract-ui/v1";
    public static final String MANAGER_KEY = "contractManager";

    /** Every live operation (D36 items 12 to 16) with its caller (D26, E3). */
    @Bean
    public List<Route> routes() {
        MediaType actuator = MediaType.parseMediaType(HealthController.MEDIA_TYPE);
        return List.of(
                Route.of("GET", "/health", "checkLiveness", Access.PUBLIC, BodyKind.NONE)
                        .produces(actuator, MediaType.APPLICATION_JSON),
                Route.of("GET", BASE + "/health", "checkLiveness", Access.PUBLIC, BodyKind.NONE)
                        .produces(actuator, MediaType.APPLICATION_JSON),
                Route.of("GET", "/actuator/prometheus", "metrics", Access.PUBLIC, BodyKind.NONE)
                        .produces(MediaType.ALL),
                Route.of("GET", BASE + "/openapi.yaml", "openapi", Access.PUBLIC, BodyKind.NONE)
                        .produces(MediaType.ALL),
                Route.of("GET", BASE + "/contractOffers", "getAllContractOffers", Access.READ, BodyKind.NONE)
                        .query("page", "size"),
                Route.of(
                        "GET",
                        BASE + "/contractOffers/{contractNegotiationId}",
                        "getContractOffer",
                        Access.READ,
                        BodyKind.NONE),
                Route.of(
                                "POST",
                                BASE + "/contractOffers/{contractNegotiationId}",
                                "createContractOfferPresentation",
                                Access.KEY,
                                BodyKind.JSON_REQUIRED)
                        .keys(MANAGER_KEY),
                Route.of(
                        "PATCH",
                        BASE + "/contractOffers/{contractNegotiationId}/{operation}",
                        "setContractOfferState",
                        Access.WRITE,
                        BodyKind.NONE));
    }

    @Bean
    public ApiKeys apiKeys(UiProperties properties) {
        return new ApiKeys(Map.of(MANAGER_KEY, properties.uiApiKey() == null ? "" : properties.uiApiKey()));
    }

    @Bean
    public Neighbour contractManager(UiProperties properties, RestClient.Builder builder, CircuitBreakers breakers) {
        return new Neighbour("contractManager", properties.managerUrl(), builder.build(), breakers);
    }

    @Bean
    public SchedulerLock schedulerLock(DataSource dataSource) {
        return new SchedulerLock(dataSource);
    }

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }
}
