package eu.simpl.contract.common.config;

import eu.simpl.contract.common.client.NeighbourClientFactory;
import eu.simpl.contract.common.security.ApiKeyRegistry;
import eu.simpl.contract.common.security.TokenAuthenticator;
import eu.simpl.contract.common.web.CorrelationIdFilter;
import eu.simpl.contract.common.web.GateFilter;
import eu.simpl.contract.common.web.HealthForwardFilter;
import eu.simpl.contract.common.web.ProblemResponder;
import eu.simpl.contract.common.web.RouteTable;
import io.micrometer.observation.ObservationRegistry;
import java.time.Duration;
import java.util.List;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

/** Filters and shared beans of both services. */
@Configuration
public class CommonWebConfiguration {

    @Bean
    public ProblemResponder problemResponder(JsonMapper mapper) {
        return new ProblemResponder(mapper);
    }

    @Bean
    public FilterRegistrationBean<CorrelationIdFilter> correlationIdFilter() {
        FilterRegistrationBean<CorrelationIdFilter> bean = new FilterRegistrationBean<>(new CorrelationIdFilter());
        bean.setOrder(Ordered.HIGHEST_PRECEDENCE + 10);
        return bean;
    }

    @Bean
    public FilterRegistrationBean<HealthForwardFilter> healthForwardFilter(
            ServiceRoutes routes, ProblemResponder problems) {
        FilterRegistrationBean<HealthForwardFilter> bean =
                new FilterRegistrationBean<>(new HealthForwardFilter(routes.basePath(), problems));
        bean.setOrder(Ordered.HIGHEST_PRECEDENCE + 20);
        return bean;
    }

    @Bean
    public FilterRegistrationBean<GateFilter> gateFilter(
            ServiceRoutes routes, ApiKeyRegistry keys, TokenAuthenticator tokens, ProblemResponder problems) {
        GateFilter gate = new GateFilter(
                new RouteTable(routes.routes()),
                keys,
                tokens,
                problems,
                List.of("/actuator/health", "/health", routes.basePath() + "/health", "/error"));
        FilterRegistrationBean<GateFilter> bean = new FilterRegistrationBean<>(gate);
        bean.setOrder(Ordered.HIGHEST_PRECEDENCE + 30);
        return bean;
    }

    @Bean
    public NeighbourClientFactory neighbourClientFactory(
            RestClient.Builder builder,
            ObjectProvider<ObservationRegistry> observations,
            @Value("${simpl.client.breaker-open-seconds:30}") long openSeconds,
            @Value("${simpl.client.connect-timeout:PT2S}") Duration connectTimeout) {
        // Q7: the observation of each outgoing call carries the W3C trace context (traceparent) to the neighbour
        observations.ifAvailable(builder::observationRegistry);
        return new NeighbourClientFactory(builder, Duration.ofSeconds(openSeconds), connectTimeout);
    }
}
