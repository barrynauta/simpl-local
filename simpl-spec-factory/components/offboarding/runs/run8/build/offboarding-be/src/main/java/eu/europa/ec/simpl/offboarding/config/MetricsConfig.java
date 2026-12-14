package eu.europa.ec.simpl.offboarding.config;

import eu.europa.ec.simpl.offboarding.web.ProblemWriter;
import io.micrometer.common.KeyValue;
import io.micrometer.common.KeyValues;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.server.observation.DefaultServerRequestObservationConvention;
import org.springframework.http.server.observation.ServerRequestObservationContext;

/** Adds the operation name to http_server_requests_seconds (D139). */
@Configuration
public class MetricsConfig {

    @Bean
    DefaultServerRequestObservationConvention operationTag() {
        return new DefaultServerRequestObservationConvention() {
            @Override
            public KeyValues getLowCardinalityKeyValues(ServerRequestObservationContext context) {
                Object operation = context.getCarrier().getAttribute(ProblemWriter.OPERATION);
                return super.getLowCardinalityKeyValues(context)
                        .and(KeyValue.of("operation", operation == null ? "none" : operation.toString()));
            }
        };
    }
}
