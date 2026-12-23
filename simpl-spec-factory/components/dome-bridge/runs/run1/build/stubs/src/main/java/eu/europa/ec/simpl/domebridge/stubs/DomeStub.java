package eu.europa.ec.simpl.domebridge.stubs;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.github.tomakehurst.wiremock.client.ResponseDefinitionBuilder;
import com.github.tomakehurst.wiremock.http.Request;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Arrays;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/** The DOME stub: the productOffering subset of TMF620, and the stub-only token endpoint. */
final class DomeStub extends StatefulStub {

    private static final String OFFERINGS = "/tmf-api/productCatalogManagement/v4/productOffering";
    private static final List<String> TEXT_ATTRIBUTES =
            List.of("name", "description", "category.name", "productSpecification.name");
    private static final List<String> FILTERS = Stream.concat(
                    TEXT_ATTRIBUTES.stream(), Stream.of("simplExternalReference"))
            .toList();
    private static final Pattern REFUSED_CLIENT = Pattern.compile("wrong|bad|refuse|invalid|reject");

    private final JsonNode seed;
    private final Map<String, ObjectNode> offerings = new LinkedHashMap<>();
    private int created;

    DomeStub(JsonNode seed) {
        this.seed = seed;
        resetState();
    }

    @Override
    public String getName() {
        return "dome";
    }

    @Override
    void resetState() {
        offerings.clear();
        seed(seed);
    }

    @Override
    void seed(JsonNode records) {
        records.forEach(record -> offerings.put(record.path("id").asText(), record.deepCopy()));
    }

    @Override
    JsonNode state() {
        return JSON.valueToTree(offerings.values());
    }

    @Override
    ObjectNode error(int status, String reason, String message) {
        return JSON.createObjectNode()
                .put("code", Integer.toString(status))
                .put("reason", reason)
                .put("message", message)
                .put("status", Integer.toString(status));
    }

    @Override
    String operationOf(Request request) {
        String path = path(request);
        String method = request.getMethod().getName();
        if (path.equals("/oauth2/token")) {
            return "POST".equals(method) ? "token" : null;
        }
        if (path.equals(OFFERINGS)) {
            return switch (method) {
                case "GET" -> query(request, "simplExternalReference") == null ? "search" : "lookup";
                case "POST" -> "create";
                default -> null;
            };
        }
        if (path.startsWith(OFFERINGS + "/")) {
            return switch (method) {
                case "GET" -> "read";
                case "PATCH" -> "patch";
                default -> null;
            };
        }
        return null;
    }

    @Override
    ResponseDefinitionBuilder answer(String operation, Request request) throws Exception {
        return switch (operation) {
            case "token" -> token(request);
            case "search", "lookup" -> list(request);
            case "create" -> create(request);
            case "read" -> read(id(request));
            default -> patch(id(request), request);
        };
    }

    private ResponseDefinitionBuilder token(Request request) {
        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Basic ")) {
            return json(401, JSON.createObjectNode().put("error", "invalid_client"));
        }
        if (!request.getBodyAsString().contains("grant_type=client_credentials")) {
            return json(400, JSON.createObjectNode().put("error", "unsupported_grant_type"));
        }
        String client = new String(Base64.getDecoder().decode(header.substring(6)), StandardCharsets.UTF_8);
        if (REFUSED_CLIENT.matcher(client.toLowerCase(Locale.ROOT)).find()) {
            return json(401, JSON.createObjectNode().put("error", "invalid_client"));
        }
        return json(
                200,
                JSON.createObjectNode()
                        .put("access_token", "stub-token-" + System.nanoTime())
                        .put("token_type", "Bearer")
                        .put("expires_in", 300));
    }

    private ResponseDefinitionBuilder list(Request request) {
        List<ObjectNode> found = offerings.values().stream()
                .filter(offering -> matchesText(offering, request) && matchesFilters(offering, request))
                .toList();
        int offset = number(request, "offset", 0);
        int limit = number(request, "limit", Integer.MAX_VALUE);
        ArrayNode page = JSON.createArrayNode();
        found.stream().skip(offset).limit(limit).forEach(page::add);
        return json(200, page)
                .withHeader("X-Result-Count", Integer.toString(page.size()))
                .withHeader("X-Total-Count", Integer.toString(found.size()));
    }

    private static boolean matchesText(ObjectNode offering, Request request) {
        String text = query(request, "q");
        if (text == null) {
            return true;
        }
        String fields = query(request, "qFields");
        List<String> attributes = fields == null ? TEXT_ATTRIBUTES : Arrays.asList(fields.split(","));
        String wanted = text.toLowerCase(Locale.ROOT);
        return attributes.stream()
                .flatMap(attribute -> values(offering, attribute))
                .anyMatch(value -> value.toLowerCase(Locale.ROOT).contains(wanted));
    }

    private static boolean matchesFilters(ObjectNode offering, Request request) {
        return FILTERS.stream()
                .filter(name -> query(request, name) != null)
                .allMatch(name -> values(offering, name).anyMatch(query(request, name)::equals));
    }

    /** The texts at an attribute, through references and lists of references. */
    private static Stream<String> values(JsonNode node, String attribute) {
        int dot = attribute.indexOf('.');
        JsonNode value = node.path(dot < 0 ? attribute : attribute.substring(0, dot));
        if (dot < 0) {
            return value.isValueNode() ? Stream.of(value.asText()) : Stream.empty();
        }
        String rest = attribute.substring(dot + 1);
        return value.isArray()
                ? Stream.iterate(0, i -> i < value.size(), i -> i + 1).flatMap(i -> values(value.get(i), rest))
                : values(value, rest);
    }

    private ResponseDefinitionBuilder create(Request request) throws Exception {
        if (!hasBearer(request)) {
            return failure(401, "Unauthorized", "No bearer token");
        }
        if (!(JSON.readTree(request.getBodyAsString()) instanceof ObjectNode body)
                || !body.path("name").isTextual()) {
            return failure(400, "Invalid body", "name is required");
        }
        String id = "po-new-" + ++created;
        ObjectNode offering = JSON.createObjectNode().put("id", id).put("href", "https://dome.example" + OFFERINGS + "/" + id);
        offering.setAll(body);
        if (!offering.has("lifecycleStatus")) {
            offering.put("lifecycleStatus", "Active");
        }
        offering.put("lastUpdate", Instant.now().toString());
        offerings.put(id, offering);
        return json(201, offering);
    }

    private ResponseDefinitionBuilder read(String id) {
        ObjectNode offering = offerings.get(id);
        return offering == null ? failure(404, "Not found", "No such productOffering") : json(200, offering);
    }

    private ResponseDefinitionBuilder patch(String id, Request request) throws Exception {
        if (!hasBearer(request)) {
            return failure(401, "Unauthorized", "No bearer token");
        }
        ObjectNode offering = offerings.get(id);
        if (offering == null) {
            return failure(404, "Not found", "No such productOffering");
        }
        offering.setAll((ObjectNode) JSON.readTree(request.getBodyAsString()));
        offering.put("lastUpdate", Instant.now().toString());
        return json(200, offering);
    }

    private static String id(Request request) {
        return java.net.URLDecoder.decode(path(request).substring(OFFERINGS.length() + 1), StandardCharsets.UTF_8);
    }

    private static int number(Request request, String name, int defaultValue) {
        String value = query(request, name);
        return value == null ? defaultValue : Integer.parseInt(value);
    }
}
