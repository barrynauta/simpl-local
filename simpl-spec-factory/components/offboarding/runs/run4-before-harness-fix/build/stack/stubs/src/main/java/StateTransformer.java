import com.github.tomakehurst.wiremock.common.Json;
import com.github.tomakehurst.wiremock.extension.ResponseTransformerV2;
import com.github.tomakehurst.wiremock.http.Request;
import com.github.tomakehurst.wiremock.http.Response;
import com.github.tomakehurst.wiremock.stubbing.ServeEvent;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Keeps the participant status and the credential status the service sets (E113, E116) and answers them on the
 * next reads. Applies to every answer of the Identity Provider stub; everything else is what the mapping says.
 */
public class StateTransformer implements ResponseTransformerV2 {

    private static final String BASE = "/idp/tier1/v2";
    private static final Pattern STATUS = Pattern.compile(BASE + "/participants/([^/?]+)/status");
    private static final Pattern PARTICIPANT = Pattern.compile(BASE + "/participants/([^/?]+)");
    private static final Pattern LIST = Pattern.compile(BASE + "/participants");
    private static final Pattern CREDENTIALS = Pattern.compile(BASE + "/participants/([^/?]+)/credentials");
    private static final Pattern CREDENTIAL = Pattern.compile(BASE + "/credentials/([^/?]+)");

    static final Map<String, String> participantStatus = new ConcurrentHashMap<>();
    static final Map<String, String> credentialStatus = new ConcurrentHashMap<>();
    /** Credentials seen per participant, in first-seen order, and the participants with a changed credential. */
    static final Map<String, Map<String, Map<String, Object>>> seen = new ConcurrentHashMap<>();
    static final Map<String, Boolean> changed = new ConcurrentHashMap<>();
    /** Addendum (run 4): the participant that last took a credential id, and the ones that gave it up. */
    static final Map<String, String> owner = new ConcurrentHashMap<>();
    static final java.util.Set<String> retired = ConcurrentHashMap.newKeySet();

    /** A new participant that shows a credential id used before gets it as a fresh credential (the test pool reuses agent hosts). */
    static void claim(String participantId, String cid) {
        String current = owner.putIfAbsent(cid, participantId);
        if (current != null && !current.equals(participantId) && !retired.contains(participantId)) {
            retired.add(current);
            owner.put(cid, participantId);
            credentialStatus.remove(cid);
        }
    }

    @Override
    public String getName() {
        return "idp-state";
    }

    @Override
    public boolean applyGlobally() {
        return true;
    }

    @Override
    public Response transform(Response response, ServeEvent event) {
        Request request = event.getRequest();
        String path = request.getUrl().split("\\?", 2)[0];
        if (!path.startsWith(BASE) || response.getStatus() >= 300 || response.getStatus() < 200) {
            return response;
        }
        try {
            String method = request.getMethod().getName();
            Matcher m;
            if ("PUT".equals(method) && (m = STATUS.matcher(path)).matches()) {
                Object status = Json.read(request.getBodyAsString(), Map.class).get("status");
                if (status instanceof String s) {
                    participantStatus.put(m.group(1), s);
                }
                return response;
            }
            if ("PATCH".equals(method) && (m = CREDENTIAL.matcher(path)).matches()) {
                String cid = decode(m.group(1));
                Object status = Json.read(request.getBodyAsString(), Map.class).get("status");
                if (status instanceof String s && !"REVOKED".equals(credentialStatus.get(cid))) {
                    credentialStatus.put(cid, s);
                    for (Map.Entry<String, Map<String, Map<String, Object>>> e : seen.entrySet()) {
                        if (e.getValue().containsKey(cid)) {
                            changed.put(e.getKey(), true);
                        }
                    }
                }
                return response;
            }
            if (!"GET".equals(method)) {
                return response;
            }
            String body = response.getBodyAsString();
            if (body == null || body.isBlank()) {
                return response;
            }
            if ((m = STATUS.matcher(path)).matches()) {
                Map<String, Object> node = Json.read(body, Map.class);
                patchParticipant(m.group(1), node);
                return with(response, node);
            }
            if ((m = CREDENTIALS.matcher(path)).matches()) {
                return with(response, credentials(m.group(1), request.queryParameter("status").isPresent()
                        ? request.queryParameter("status").firstValue() : null,
                        request.queryParameter("page").isPresent() ? request.queryParameter("page").firstValue() : "0",
                        Json.read(body, Map.class)));
            }
            if ((m = CREDENTIAL.matcher(path)).matches()) {
                Map<String, Object> node = Json.read(body, Map.class);
                String recorded = credentialStatus.get(decode(m.group(1)));
                if (recorded != null) {
                    node.put("status", recorded);
                }
                return with(response, node);
            }
            if ((m = PARTICIPANT.matcher(path)).matches()) {
                Map<String, Object> node = Json.read(body, Map.class);
                patchParticipant(m.group(1), node);
                return with(response, node);
            }
            if (LIST.matcher(path).matches()) {
                Map<String, Object> node = Json.read(body, Map.class);
                if (node.get("items") instanceof List<?> items) {
                    for (Object item : items) {
                        if (item instanceof Map<?, ?> map && map.get("id") instanceof String id) {
                            @SuppressWarnings("unchecked")
                            Map<String, Object> participant = (Map<String, Object>) map;
                            patchParticipant(id, participant);
                        }
                    }
                }
                return with(response, node);
            }
        } catch (RuntimeException e) {
            return response;
        }
        return response;
    }

    private static boolean claimed(String participantId, String cid) {
        claim(participantId, cid);
        return true;
    }

    @SuppressWarnings("unchecked")
    private static void patchParticipant(String id, Map<String, Object> node) {
        String status = participantStatus.get(id);
        if (status != null && node.containsKey("status")) {
            node.put("status", status);
        }
        if (node.get("agents") instanceof List<?> agents) {
            for (Object agent : agents) {
                if (agent instanceof Map<?, ?> map && map.get("credentialId") instanceof String cid && claimed(id, cid) && credentialStatus.containsKey(cid)) {
                    ((Map<String, Object>) map).put("credentialStatus", credentialStatus.get(cid));
                }
            }
        }
    }

    /** Remembers the items; once a credential of the participant changed, answers the list rebuilt by status. */
    @SuppressWarnings("unchecked")
    private static Map<String, Object> credentials(String participantId, String status, String page, Map<String, Object> node) {
        Map<String, Map<String, Object>> known = seen.computeIfAbsent(participantId, k -> new ConcurrentHashMap<>());
        if (node.get("items") instanceof List<?> items) {
            for (Object item : items) {
                if (item instanceof Map<?, ?> map && map.get("credentialId") instanceof String cid) {
                    claim(participantId, cid);
                    known.putIfAbsent(cid, new LinkedHashMap<>((Map<String, Object>) map));
                }
            }
        }
        if (!changed.containsKey(participantId)) {
            if (node.get("items") instanceof List<?> items) {
                for (Object item : items) {
                    if (item instanceof Map<?, ?> map && map.get("credentialId") instanceof String cid && credentialStatus.containsKey(cid)) {
                        ((Map<String, Object>) map).put("status", credentialStatus.get(cid));
                    }
                }
            }
            return node;
        }
        List<Object> rebuilt = new ArrayList<>();
        if ("0".equals(page) || page == null) {
            for (Map.Entry<String, Map<String, Object>> e : known.entrySet()) {
                Map<String, Object> item = new LinkedHashMap<>(e.getValue());
                String current = credentialStatus.getOrDefault(e.getKey(), String.valueOf(item.get("status")));
                item.put("status", current);
                if (status == null || status.equals(current)) {
                    rebuilt.add(item);
                }
            }
        }
        Map<String, Object> out = new LinkedHashMap<>(node);
        out.put("items", rebuilt);
        if (out.containsKey("total")) {
            out.put("total", rebuilt.size());
        }
        return out;
    }

    private static String decode(String value) {
        return java.net.URLDecoder.decode(value, java.nio.charset.StandardCharsets.UTF_8);
    }

    private static Response with(Response response, Object node) {
        return Response.Builder.like(response).but().body(Json.write(node)).build();
    }
}
