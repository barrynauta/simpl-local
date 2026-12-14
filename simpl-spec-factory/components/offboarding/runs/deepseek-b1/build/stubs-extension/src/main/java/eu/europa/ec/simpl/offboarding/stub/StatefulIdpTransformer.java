package eu.europa.ec.simpl.offboarding.stub;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.github.tomakehurst.wiremock.common.FileSource;
import com.github.tomakehurst.wiremock.extension.Parameters;
import com.github.tomakehurst.wiremock.extension.ResponseTransformer;
import com.github.tomakehurst.wiremock.http.Request;
import com.github.tomakehurst.wiremock.http.Response;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Makes the Identity Provider stub stateful (E113, E116, E124): the status a participant is set to
 * with PUT /participants/{id}/status and the status a credential is set to with
 * PATCH /credentials/{credentialId} are remembered and answered on later reads, per participant.
 * A write only records the change when the base response is a success (a failed PUT/PATCH leaves
 * the state unchanged, D134, E116).
 */
public class StatefulIdpTransformer extends ResponseTransformer {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private static final Pattern PARTICIPANT_PATH = Pattern.compile(".*/participants/([^/]+)$");
    private static final Pattern PARTICIPANT_STATUS_PATH = Pattern.compile(".*/participants/([^/]+)/status$");
    private static final Pattern PARTICIPANT_CREDENTIALS_PATH = Pattern.compile(".*/participants/([^/]+)/credentials$");
    private static final Pattern CREDENTIAL_PATH = Pattern.compile(".*/credentials/([^/]+)$");

    private static final Map<String, String> PARTICIPANT_STATUS = new ConcurrentHashMap<>();
    private static final Map<String, Map<String, String>> CREDENTIALS = new ConcurrentHashMap<>();
    private static final Map<String, String> CREDENTIAL_OWNER = new ConcurrentHashMap<>();

    @Override
    public String getName() {
        return "stateful-idp";
    }

    @Override
    public boolean applyGlobally() {
        return true;
    }

    @Override
    public Response transform(Request request, Response response, FileSource files, Parameters parameters) {
        String path = request.getUrl();
        String method = request.getMethod().getName();
        boolean success = response.getStatus() >= 200 && response.getStatus() < 300;

        if ("PUT".equals(method)) {
            Matcher m = PARTICIPANT_STATUS_PATH.matcher(path);
            if (m.matches()) {
                return transformPutStatus(request, response, m.group(1), success);
            }
        }
        if ("PATCH".equals(method)) {
            Matcher m = CREDENTIAL_PATH.matcher(path);
            if (m.matches()) {
                return transformPatchCredential(request, response, m.group(1), success);
            }
        }
        if ("GET".equals(method)) {
            Matcher s = PARTICIPANT_STATUS_PATH.matcher(path);
            if (s.matches()) {
                return transformGetStatus(response, s.group(1));
            }
            Matcher c = PARTICIPANT_CREDENTIALS_PATH.matcher(path);
            if (c.matches()) {
                return transformGetCredentials(request, response, c.group(1));
            }
            Matcher cr = CREDENTIAL_PATH.matcher(path);
            if (cr.matches()) {
                return transformGetCredential(response, cr.group(1));
            }
            Matcher p = PARTICIPANT_PATH.matcher(path);
            if (p.matches()) {
                return transformGetParticipant(response, p.group(1));
            }
        }
        return response;
    }

    private Response transformPutStatus(Request request, Response response, String participantId, boolean success) {
        if (!success) {
            return response;
        }
        String status = readStatus(request.getBodyAsString());
        if (status != null) {
            PARTICIPANT_STATUS.put(participantId, status);
        }
        return response;
    }

    private Response transformPatchCredential(Request request, Response response, String credentialId, boolean success) {
        if (!success) {
            return response;
        }
        String status = readStatus(request.getBodyAsString());
        if (status == null) {
            return response;
        }
        String owner = CREDENTIAL_OWNER.get(credentialId);
        if (owner != null) {
            CREDENTIALS.computeIfAbsent(owner, k -> new ConcurrentHashMap<>()).put(credentialId, status);
        }
        return response;
    }

    private Response transformGetStatus(Response response, String participantId) {
        String stored = PARTICIPANT_STATUS.get(participantId);
        if (stored == null) {
            return response;
        }
        ObjectNode node = MAPPER.createObjectNode();
        node.put("id", participantId);
        node.put("status", stored);
        return withJson(response, node);
    }

    private Response transformGetCredential(Response response, String credentialId) {
        String owner = CREDENTIAL_OWNER.get(credentialId);
        String stored = owner == null ? null : CREDENTIALS.getOrDefault(owner, Map.of()).get(credentialId);
        if (stored == null) {
            return response;
        }
        ObjectNode node = MAPPER.createObjectNode();
        node.put("credentialId", credentialId);
        node.put("status", stored);
        return withJson(response, node);
    }

    private Response transformGetCredentials(Request request, Response response, String participantId) {
        // Learn the participant's credential ids from the base answer and seed their initial statuses.
        JsonNode base = parse(response.getBodyAsString());
        ArrayNode baseItems = items(base);
        Map<String, String> perParticipant = CREDENTIALS.computeIfAbsent(participantId, k -> new ConcurrentHashMap<>());
        if (baseItems != null) {
            for (JsonNode item : baseItems) {
                JsonNode idNode = item.get("credentialId");
                JsonNode statusNode = item.get("status");
                if (idNode == null || idNode.isNull()) {
                    continue;
                }
                String credentialId = idNode.asText();
                String status = statusNode == null ? null : statusNode.asText();
                CREDENTIAL_OWNER.put(credentialId, participantId);
                if (status != null) {
                    perParticipant.putIfAbsent(credentialId, status);
                }
            }
        }

        String wantedStatus = firstQuery(request, "status");
        ArrayNode result = MAPPER.createArrayNode();
        for (Map.Entry<String, String> e : perParticipant.entrySet()) {
            String status = e.getValue();
            if (wantedStatus == null || wantedStatus.equals(status)) {
                ObjectNode item = MAPPER.createObjectNode();
                item.put("credentialId", e.getKey());
                item.put("status", status);
                result.add(item);
            }
        }
        ObjectNode node = MAPPER.createObjectNode();
        node.set("items", result);
        return withJson(response, node);
    }

    private Response transformGetParticipant(Response response, String participantId) {
        JsonNode body = parse(response.getBodyAsString());
        if (body == null || !body.isObject()) {
            return response;
        }
        ObjectNode node = (ObjectNode) body;
        String stored = PARTICIPANT_STATUS.get(participantId);
        if (stored != null) {
            node.put("status", stored);
        }
        JsonNode agents = node.get("agents");
        if (agents != null && agents.isArray()) {
            for (JsonNode agent : agents) {
                if (!agent.isObject()) {
                    continue;
                }
                JsonNode idNode = agent.get("credentialId");
                if (idNode != null && !idNode.isNull()) {
                    CREDENTIAL_OWNER.put(idNode.asText(), participantId);
                    String override = CREDENTIALS.getOrDefault(participantId, Map.of()).get(idNode.asText());
                    if (override != null) {
                        ((ObjectNode) agent).put("credentialStatus", override);
                    }
                }
            }
        }
        return withJson(response, node);
    }

    private static String readStatus(String body) {
        if (body == null) {
            return null;
        }
        try {
            JsonNode node = MAPPER.readTree(body);
            JsonNode status = node.get("status");
            return status == null || status.isNull() ? null : status.asText();
        } catch (Exception e) {
            return null;
        }
    }

    private static JsonNode parse(String body) {
        if (body == null || body.isEmpty()) {
            return null;
        }
        try {
            return MAPPER.readTree(body);
        } catch (Exception e) {
            return null;
        }
    }

    private static ArrayNode items(JsonNode body) {
        if (body == null || !body.isObject()) {
            return null;
        }
        JsonNode items = body.get("items");
        return items != null && items.isArray() ? (ArrayNode) items : null;
    }

    private static String firstQuery(Request request, String name) {
        var q = request.queryParameter(name);
        if (q != null && q.isPresent() && !q.values().isEmpty()) {
            return q.values().get(0);
        }
        return null;
    }

    private static Response withJson(Response response, JsonNode node) {
        try {
            byte[] bytes = MAPPER.writeValueAsBytes(node);
            return Response.Builder.like(response).but().body(bytes).build();
        } catch (Exception e) {
            return response;
        }
    }
}
