package eu.europa.ec.simpl.offboarding.config;

import eu.europa.ec.simpl.offboarding.web.OperationResolver;
import io.micrometer.common.KeyValue;
import io.micrometer.common.KeyValues;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.server.observation.DefaultServerRequestObservationConvention;
import org.springframework.http.server.observation.ServerRequestObservationContext;
import org.springframework.http.server.observation.ServerRequestObservationConvention;

/**
 * Adds the OpenAPI operationId as the {@code operation} tag of http_server_requests_seconds
 * (D139). The stock convention names the method, status, outcome, exception and uri; the contract
 * names the operation and status, so the operation tag is appended to the low cardinality keys.
 */
@Configuration
public class ObservationConfig {

    @Bean
    ServerRequestObservationConvention serverRequestObservationConvention(OperationResolver operations) {
        return new DefaultServerRequestObservationConvention() {
            @Override
            public KeyValues getLowCardinalityKeyValues(ServerRequestObservationContext context) {
                KeyValues values = super.getLowCardinalityKeyValues(context);
                String operation = operations.resolve(context.getCarrier());
                return operation == null ? values : values.and(KeyValue.of("operation", operation));
            }
        };
    }
}
