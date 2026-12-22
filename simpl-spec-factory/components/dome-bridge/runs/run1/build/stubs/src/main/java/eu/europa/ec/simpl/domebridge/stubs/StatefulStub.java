package eu.europa.ec.simpl.domebridge.stubs;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.github.tomakehurst.wiremock.client.ResponseDefinitionBuilder;
import com.github.tomakehurst.wiremock.extension.ResponseDefinitionTransformerV2;
import com.github.tomakehurst.wiremock.http.Request;
import com.github.tomakehurst.wiremock.http.ResponseDefinition;
import com.github.tomakehurst.wiremock.stubbing.ServeEvent;
import java.util.ArrayList;
import java.util.List;

/** A WireMock extension that answers from state in memory, and lets tests order faults for the next calls. */
abstract class StatefulStub implements ResponseDefinitionTransformerV2 {

    static final ObjectMapper JSON = new ObjectMapper();

    private final List<Fault> faults = new ArrayList<>();

    /** The name of the operation of a request, or null when the contract has none. */
    abstract String operationOf(Request request);

    /** Does the work of an operation. */
    abstract ResponseDefinitionBuilder answer(String operation, Request request) throws Exception;

    /** The body of an error answer. */
    abstract ObjectNode error(int status, String reason, String message);

    /** Back to the state at start. */
    abstract void resetState();

    /** The state, for tests to read. */
    abstract JsonNode state();

    /** Adds records to the state. */
    abstract void seed(JsonNode records);

    @Override
    public final boolean applyGlobally() {
        return false;
    }

    synchronized void reset() {
        faults.clear();
        resetState();
    }

    synchronized void order(Fault fault) {
        faults.add(fault.count() == 0 ? fault.times(1) : fault);
    }

    synchronized void clearFaults() {
        faults.clear();
    }

    @Override
    public final synchronized ResponseDefinition transform(ServeEvent event) {
        Request request = event.getRequest();
        String operation = operationOf(request);
        if (operation == null) {
            return failure(404, "Not found", "The stub contract has no such operation").build();
        }
        Fault fault = next(operation);
        ResponseDefinitionBuilder answer = fault == null ? work(operation, request) : faulty(fault, operation, request);
        return answer.build();
    }

    private ResponseDefinitionBuilder faulty(Fault fault, String operation, Request request) {
        if (fault.drop()) {
            if (fault.doWork()) {
                work(operation, request);
            }
            return new ResponseDefinitionBuilder()
                    .withFault(com.github.tomakehurst.wiremock.http.Fault.CONNECTION_RESET_BY_PEER);
        }
        ResponseDefinitionBuilder answer;
        if (fault.status() == null && fault.body() == null) {
            answer = work(operation, request);
        } else {
            if (fault.doWork()) {
                work(operation, request);
            }
            int status = fault.status() == null ? 200 : fault.status();
            answer = fault.body() == null
                    ? failure(status, fault.reason() == null ? "Fault ordered by a test" : fault.reason(), fault.message())
                    : new ResponseDefinitionBuilder().withStatus(status).withBody(fault.body());
        }
        return fault.delayMs() > 0 ? answer.withFixedDelay(fault.delayMs()) : answer;
    }

    private ResponseDefinitionBuilder work(String operation, Request request) {
        try {
            return answer(operation, request);
        } catch (Exception e) {
            return failure(400, "Malformed request", e.getClass().getSimpleName());
        }
    }

    private Fault next(String operation) {
        for (int i = 0; i < faults.size(); i++) {
            Fault fault = faults.get(i);
            if (fault.concerns(operation)) {
                if (fault.count() == 1) {
                    faults.remove(i);
                } else if (fault.count() > 1) {
                    faults.set(i, fault.times(fault.count() - 1));
                }
                return fault;
            }
        }
        return null;
    }

    final ResponseDefinitionBuilder failure(int status, String reason, String message) {
        return json(status, error(status, reason, message));
    }

    static ResponseDefinitionBuilder json(int status, JsonNode body) {
        return new ResponseDefinitionBuilder()
                .withStatus(status)
                .withHeader("Content-Type", "application/json")
                .withBody(body.toString());
    }

    static boolean hasBearer(Request request) {
        String header = request.getHeader("Authorization");
        return header != null && header.startsWith("Bearer ") && header.length() > "Bearer ".length();
    }

    static String path(Request request) {
        return request.getUrl().split("\\?", 2)[0];
    }

    static String query(Request request, String name) {
        var parameter = request.queryParameter(name);
        return parameter.isPresent() ? parameter.firstValue() : null;
    }
}
