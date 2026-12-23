package eu.europa.ec.simpl.domebridge.adapter.out.dome;

import eu.europa.ec.simpl.domebridge.config.DomeProperties;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.Clock;
import java.time.Duration;
import java.util.EnumMap;
import java.util.Map;
import org.apache.camel.CamelContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Builds the Simpl HTTP client, the circuits and the routes to DOME. */
@Configuration
class DomeConfiguration {

    @Bean
    DomeCircuits domeCircuits(DomeProperties properties, Clock clock) {
        return new DomeCircuits(properties.circuit(), clock);
    }

    @Bean
    DomeRoutes domeRoutes(
            DomeProperties properties, DomeCircuits circuits, MeterRegistry registry, CamelContext camel) {
        DomeMetrics metrics = new DomeMetrics(registry);
        Map<DomeChannel, Duration> timeouts = new EnumMap<>(DomeChannel.class);
        for (DomeChannel channel : DomeChannel.values()) {
            int millis = channel == DomeChannel.SEARCH
                    ? properties.search().timeoutMs()
                    : properties.publication().timeoutMs();
            timeouts.put(channel, Duration.ofMillis(millis));
            camel.getRegistry().bind(channel.circuitName(), circuits.of(channel));
            metrics.watch(channel, circuits.of(channel));
        }
        DomeCalls calls = new DomeCalls(DomeHttpClient.create(), timeouts, metrics);
        return new DomeRoutes(calls, properties.search().retries());
    }
}
