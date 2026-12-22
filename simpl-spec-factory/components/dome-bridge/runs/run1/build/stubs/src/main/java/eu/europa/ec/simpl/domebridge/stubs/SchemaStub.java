package eu.europa.ec.simpl.domebridge.stubs;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.github.tomakehurst.wiremock.client.ResponseDefinitionBuilder;
import com.github.tomakehurst.wiremock.http.Request;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** The Schema Manager stub: keeps the loaded schemas of the two DOME types (D13). */
final class SchemaStub extends StatefulStub {

    private static final List<String> TYPES = List.of("DOME_SEARCH", "DOME_PUBLICATION");

    private final Map<String, JsonNode> schemas = new TreeMap<>();

    @Override
    public String getName() {
        return "schemas";
    }

    @Override
    void resetState() {
        schemas.clear();
    }

    @Override
    void seed(JsonNode records) {
        records.forEach(schema -> schemas.put(schema.path("type").asText(), schema));
    }

    @Override
    JsonNode state() {
        return JSON.valueToTree(schemas.values());
    }

    @Override
    ObjectNode error(int status, String reason, String message) {
        String name = status == 404 ? "notFound" : status == 401 ? "unauthorized" : "badRequest";
        return JSON.createObjectNode()
                .put("type", "urn:problem-type:simpl:schemaManager:" + name)
                .put("title", reason)
                .put("status", status);
    }

    @Override
    String operationOf(Request request) {
        if (!path(request).equals("/schemas")) {
            return null;
        }
        return switch (request.getMethod().getName()) {
            case "GET" -> "read";
            case "POST" -> "load";
            default -> null;
        };
    }

    @Override
    ResponseDefinitionBuilder answer(String operation, Request request) throws Exception {
        if (!hasBearer(request)) {
            return failure(401, "No valid bearer token", null);
        }
        if ("read".equals(operation)) {
            String type = query(request, "type");
            if (type == null || !TYPES.contains(type)) {
                return failure(400, "Unknown schema type", null);
            }
            return schemas.containsKey(type) ? json(200, schemas.get(type)) : failure(404, "No schema loaded", null);
        }
        JsonNode schema = JSON.readTree(request.getBodyAsString());
        if (!TYPES.contains(schema.path("type").asText())
                || !schema.path("version").isTextual()
                || !schema.path("fields").isArray()) {
            return failure(400, "Not a DOME schema", null);
        }
        schemas.put(schema.path("type").asText(), schema);
        return json(200, schema);
    }
}
