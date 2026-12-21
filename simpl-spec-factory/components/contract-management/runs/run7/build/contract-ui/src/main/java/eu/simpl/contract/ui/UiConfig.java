package eu.simpl.contract.ui;

import eu.simpl.contract.common.outbound.Outbound;
import eu.simpl.contract.common.security.ApiKeys;
import eu.simpl.contract.common.security.Route;
import eu.simpl.contract.common.security.RouteTable;
import java.time.Duration;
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

/** Operations, keys and infrastructure beans of the Contract UI backend. */
@Configuration
@EnableScheduling
@EnableSchedulerLock(defaultLockAtMostFor = "PT30S")
public class UiConfig {
    public static final String BASE = "/contract-ui/v1";
    public static final String CONTRACT_MANAGER = "contract-manager";

    public static List<Route> routes() {
        String actuator = "application/vnd.spring-boot.actuator.v3+json";
        return List.of(
                Route.of("GET", "/health", "checkLiveness").produces(actuator).build(),
                Route.of("GET", "/health/liveness", "livenessProbe")
                        .produces(actuator)
                        .build(),
                Route.of("GET", BASE + "/health", "checkLiveness")
                        .produces(actuator)
                        .build(),
                Route.of("GET", BASE + "/openapi.yaml", "openapi")
                        .produces("application/yaml")
                        .build(),
                Route.of("GET", "/actuator/prometheus", "prometheus")
                        .produces("text/plain", "application/openmetrics-text")
                        .build(),
                Route.of("POST", BASE + "/contractOffers/{contractNegotiationId}", "createContractOfferPresentation")
                        .apiKey(CONTRACT_MANAGER)
                        .json(true)
                        .build(),
                Route.of("GET", BASE + "/contractOffers/{contractNegotiationId}", "getContractOffer")
                        .bearer("CONTRACT_READ", "CONTRACT_WRITE")
                        .build(),
                Route.of("GET", BASE + "/contractOffers", "getAllContractOffers")
                        .bearer("CONTRACT_READ", "CONTRACT_WRITE")
                        .query("page", "size")
                        .build(),
                Route.of("PATCH", BASE + "/contractOffers/{contractNegotiationId}/{operation}", "setContractOfferState")
                        .bearer("CONTRACT_WRITE")
                        .build());
    }

    @Bean
    public RouteTable routeTable() {
        return new RouteTable(routes());
    }

    @Bean
    public ApiKeys apiKeys(@Value("${app.keys.contract-manager}") String key) {
        return new ApiKeys(Map.of(CONTRACT_MANAGER, key));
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
