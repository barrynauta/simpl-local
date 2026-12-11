package eu.europa.ec.simpl.offboarding.web;

import io.micrometer.common.KeyValues;
import org.springframework.http.server.observation.DefaultServerRequestObservationConvention;
import org.springframework.http.server.observation.ServerRequestObservationContext;

/** Adds the tag 'operation' (operationId) to http_server_requests_seconds (D139). */
public class OperationObservationConvention extends DefaultServerRequestObservationConvention {
    @Override
    public KeyValues getLowCardinalityKeyValues(ServerRequestObservationContext context) {
        String operation = Routes.operation(
                context.getCarrier().getMethod(), context.getCarrier().getRequestURI());
        return super.getLowCardinalityKeyValues(context).and("operation", operation);
    }
}
