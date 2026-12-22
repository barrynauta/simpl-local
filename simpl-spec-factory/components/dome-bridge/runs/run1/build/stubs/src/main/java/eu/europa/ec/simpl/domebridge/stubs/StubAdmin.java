package eu.europa.ec.simpl.domebridge.stubs;

import com.fasterxml.jackson.databind.JsonNode;
import com.github.tomakehurst.wiremock.admin.Router;
import com.github.tomakehurst.wiremock.extension.AdminApiExtension;
import com.github.tomakehurst.wiremock.extension.StubLifecycleListener;
import com.github.tomakehurst.wiremock.http.RequestMethod;
import com.github.tomakehurst.wiremock.http.ResponseDefinition;

/** Extra admin calls next to those of WireMock itself, under {@code /__admin/stub}. */
final class StubAdmin implements AdminApiExtension, StubLifecycleListener {

    private final StatefulStub stub;

    StubAdmin(StatefulStub stub) {
        this.stub = stub;
    }

    @Override
    public String getName() {
        return "stub-admin";
    }

    /** The reset of WireMock itself also resets the state. */
    @Override
    public void afterStubsReset() {
        stub.reset();
    }

    @Override
    public void contributeAdminApiRoutes(Router router) {
        router.add(RequestMethod.POST, "/stub/reset", (admin, event, parameters) -> {
            stub.reset();
            admin.resetRequests();
            return done();
        });
        router.add(RequestMethod.GET, "/stub/state", (admin, event, parameters) -> json(200, stub.state()));
        router.add(RequestMethod.POST, "/stub/seed", (admin, event, parameters) -> {
            JsonNode records = body(event.getRequest().getBodyAsString());
            stub.seed(records.isArray() ? records : StatefulStub.JSON.createArrayNode().add(records));
            return done();
        });
        router.add(RequestMethod.POST, "/stub/faults", (admin, event, parameters) -> {
            JsonNode orders = body(event.getRequest().getBodyAsString());
            for (JsonNode order : orders.isArray() ? orders : StatefulStub.JSON.createArrayNode().add(orders)) {
                stub.order(StatefulStub.JSON.convertValue(order, Fault.class));
            }
            return done();
        });
        router.add(RequestMethod.DELETE, "/stub/faults", (admin, event, parameters) -> {
            stub.clearFaults();
            return done();
        });
    }

    private static JsonNode body(String text) {
        try {
            return StatefulStub.JSON.readTree(text);
        } catch (com.fasterxml.jackson.core.JsonProcessingException e) {
            throw new IllegalArgumentException("The body is not JSON", e);
        }
    }

    private static ResponseDefinition done() {
        return json(200, StatefulStub.JSON.createObjectNode().put("status", "done"));
    }

    private static ResponseDefinition json(int status, JsonNode body) {
        return StatefulStub.json(status, body).build();
    }
}
