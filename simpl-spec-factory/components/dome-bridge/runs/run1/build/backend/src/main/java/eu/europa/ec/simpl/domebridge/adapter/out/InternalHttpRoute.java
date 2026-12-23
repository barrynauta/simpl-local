package eu.europa.ec.simpl.domebridge.adapter.out;

import org.apache.camel.builder.RouteBuilder;
import org.springframework.stereotype.Component;

/** The route under {@link InternalHttp}; the target and the method come from the caller. */
@Component
class InternalHttpRoute extends RouteBuilder {

    static final String ENDPOINT = "direct:internal-http";

    @Override
    public void configure() {
        from(ENDPOINT)
                .routeId("internal-http")
                .errorHandler(noErrorHandler())
                .to("http://internal?throwExceptionOnFailure=false&followRedirects=false")
                .convertBodyTo(String.class);
    }
}
