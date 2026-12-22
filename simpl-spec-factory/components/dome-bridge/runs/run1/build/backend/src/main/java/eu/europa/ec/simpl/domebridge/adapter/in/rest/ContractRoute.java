package eu.europa.ec.simpl.domebridge.adapter.in.rest;

import org.apache.camel.builder.RouteBuilder;
import org.apache.camel.model.rest.RestBindingMode;
import org.springframework.stereotype.Component;

/** Serves the OpenAPI document of this component, as it is built, for clients and tests. */
@Component
class ContractRoute extends RouteBuilder {

    static final String PATH = ApiOperation.Paths.BASE + "/openapi.yaml";

    @Override
    public void configure() {
        restConfiguration().component("platform-http").bindingMode(RestBindingMode.off);
        rest(PATH).get().produces("application/yaml").to("direct:contract");
        from("direct:contract")
                .routeId("contract")
                .setHeader("Content-Type", constant("application/yaml"))
                .setBody(constant("resource:classpath:openapi/dome-bridge-v1.yaml"));
    }
}
