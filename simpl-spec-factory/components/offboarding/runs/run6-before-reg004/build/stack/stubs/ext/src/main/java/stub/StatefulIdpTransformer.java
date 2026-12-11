package stub;

import com.github.tomakehurst.wiremock.extension.ResponseTransformerV2;
import com.github.tomakehurst.wiremock.http.Request;
import com.github.tomakehurst.wiremock.http.Response;
import com.github.tomakehurst.wiremock.stubbing.ServeEvent;
import wiremock.com.fasterxml.jackson.databind.JsonNode;
import wiremock.com.fasterxml.jackson.databind.ObjectMapper;
import wiremock.com.fasterxml.jackson.databind.node.ArrayNode;
import wiremock.com.fasterxml.jackson.databind.node.ObjectNode;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Makes the Identity Provider stub stateful (decisions E113, E116, E124). Whatever mapping matched, the answer is
 * adjusted with what the service set before:
 * <ul>
 * <li>PUT /participants/{id}/status answered 2xx: the status is remembered per participant and shown by later
 * getParticipant, getParticipantStatus, listParticipants and by the PUT answer itself.</li>
 * <li>PATCH /credentials/{credentialId} answered 2xx with SUSPENDED, REVOKED or VALID: remembered per participant
 * and credential id (the participant is the one that last read the credential in the same correlation id, else the
 * one that last read it at all). Later credential list reads of that participant show the new status; an item moved
 * out of the requested status filter disappears, and it appears in the list of its new status.</li>
 * </ul>
 * State is per participant, so a credential id used by an earlier participant starts fresh for a new one (E124).
 */
public class StatefulIdpTransformer implements ResponseTransformerV2 {
    private static final String BASE = "/idp/tier1/v2/";
    private static final Pattern P_STATUS = Pattern.compile("^/idp/tier1/v2/participants/([^/]+)/status$");
    private static final Pattern P_PART = Pattern.compile("^/idp/tier1/v2/participants/([^/]+)$");
    private static final Pattern P_LIST = Pattern.compile("^/idp/tier1/v2/participants/?$");
    private static final Pattern P_CREDS = Pattern.compile("^/idp/tier1/v2/participants/([^/]+)/credentials/?$");
    private static final Pattern P_CRED = Pattern.compile("^/idp/tier1/v2/credentials/([^/]+)$");
    private static final int MAX = 50_000;
    private static final ObjectMapper OM = new ObjectMapper();

    private static final class PState {
        String status;
        String statusChanged;
        final Map<String, String> credStatus = new LinkedHashMap<>();   // credentialId -> status set by PATCH
        final Map<String, ObjectNode> credSeen = new LinkedHashMap<>(); // credentialId -> last item the stub served
    }

    private static <K, V> Map<K, V> lru() {
        return Collections.synchronizedMap(new LinkedHashMap<K, V>(16, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<K, V> e) {
                return size() > MAX;
            }
        });
    }

    private final Map<String, PState> states = lru();
    private final Map<String, String> credToParticipant = lru();      // credentialId -> last reader
    private final Map<String, String> corrCredToParticipant = lru();  // correlationId|credentialId -> reader

    @Override
    public String getName() {
        return "stateful-idp";
    }

    @Override
    public boolean applyGlobally() {
        return true;
    }

    private PState st(String pid) {
        return states.computeIfAbsent(pid, k -> new PState());
    }

    @Override
    public Response transform(Response response, ServeEvent serveEvent) {
        try {
            Request req = serveEvent.getRequest();
            String path = req.getUrl();
            int q = path.indexOf('?');
            if (q >= 0) path = path.substring(0, q);
            if (!path.startsWith(BASE)) return response;
            // A mapping that sets X-Stub-Fixed answers exactly what it says: "revoked by someone else" (OFFB-9/AC6)
            // must not be overwritten with the state the service set (run 6 fix).
            if (response.getHeaders() != null && response.getHeaders().getHeader("X-Stub-Fixed").isPresent()) {
                return response;
            }
            int code = response.getStatus();
            String method = req.getMethod().getName();
            Matcher m;
            if ("PUT".equals(method) && (m = P_STATUS.matcher(path)).matches()) {
                if (code >= 200 && code < 300) {
                    JsonNode body = parse(req.getBodyAsString());
                    String s = body != null && body.hasNonNull("status") ? body.get("status").asText() : null;
                    if ("OFFBOARDING".equals(s) || "OFFBOARDED".equals(s)) {
                        PState ps = st(m.group(1));
                        synchronized (ps) {
                            ps.status = s;
                            ps.statusChanged = Instant.now().toString();
                        }
                        return withBody(response, applyParticipant(parse(response), m.group(1), false));
                    }
                }
                return response;
            }
            if ("GET".equals(method) && code == 200) {
                if ((m = P_STATUS.matcher(path)).matches()) {
                    return withBody(response, applyParticipant(parse(response), m.group(1), false));
                }
                if ((m = P_PART.matcher(path)).matches()) {
                    JsonNode b = parse(response);
                    remember(b, req, m.group(1));
                    return withBody(response, applyParticipant(b, m.group(1), true));
                }
                if (P_LIST.matcher(path).matches()) {
                    JsonNode b = parse(response);
                    if (b != null && b.has("items") && b.get("items").isArray()) {
                        for (JsonNode it : b.get("items")) {
                            if (it.hasNonNull("id")) applyParticipant(it, it.get("id").asText(), true);
                        }
                    }
                    return withBody(response, b);
                }
                if ((m = P_CREDS.matcher(path)).matches()) {
                    return withBody(response, applyCredentialList(parse(response), m.group(1), req));
                }
            }
            if ("GET".equals(method) && code == 200 && (m = P_CRED.matcher(path)).matches()) {
                return handleGetCredential(response, req, m.group(1));
            }
            if ("PATCH".equals(method) && (m = P_CRED.matcher(path)).matches() && code >= 200 && code < 300) {
                return handlePatch(response, req, m.group(1));
            }
        } catch (Exception e) {
            System.err.println("stateful-idp: " + e);
        }
        return response;
    }

    // ---- participants ----

    private JsonNode applyParticipant(JsonNode b, String pid, boolean touchTimestamp) {
        if (b == null || !b.isObject()) return b;
        PState ps = states.get(pid);
        if (ps == null || ps.status == null) return b;
        ObjectNode o = (ObjectNode) b;
        synchronized (ps) {
            o.put("status", ps.status);
            if (touchTimestamp || o.has("statusChangeTimestamp")) o.put("statusChangeTimestamp", ps.statusChanged);
        }
        return o;
    }

    private void remember(JsonNode participant, Request req, String pid) {
        if (participant == null || !participant.has("agents")) return;
        String corr = req.getHeaders().getHeader("X-Correlation-Id").isPresent()
                ? req.getHeaders().getHeader("X-Correlation-Id").firstValue() : "";
        for (JsonNode a : participant.get("agents")) {
            if (a.hasNonNull("credentialId")) associate(a.get("credentialId").asText(), pid, corr);
        }
    }

    private void associate(String credId, String pid, String corr) {
        credToParticipant.put(credId, pid);
        if (!corr.isEmpty()) corrCredToParticipant.put(corr + "|" + credId, pid);
    }

    // ---- credentials ----

    private JsonNode applyCredentialList(JsonNode b, String pid, Request req) {
        if (b == null || !b.isObject() || !b.has("items") || !b.get("items").isArray()) return b;
        String corr = req.getHeaders().getHeader("X-Correlation-Id").isPresent()
                ? req.getHeaders().getHeader("X-Correlation-Id").firstValue() : "";
        String filter = req.queryParameter("status").isPresent() ? req.queryParameter("status").firstValue() : null;
        String page = req.queryParameter("page").isPresent() ? req.queryParameter("page").firstValue() : "0";
        PState ps = st(pid);
        ObjectNode root = (ObjectNode) b;
        ArrayNode items = (ArrayNode) root.get("items");
        List<JsonNode> out = new ArrayList<>();
        synchronized (ps) {
            java.util.Set<String> present = new java.util.HashSet<>();
            for (JsonNode it : items) {
                if (!it.isObject() || !it.hasNonNull("credentialId")) {
                    out.add(it);
                    continue;
                }
                String cid = it.get("credentialId").asText();
                associate(cid, pid, corr);
                ps.credSeen.put(cid, ((ObjectNode) it).deepCopy());
                present.add(cid);
                String ov = ps.credStatus.get(cid);
                if (ov == null) {
                    out.add(it);
                    continue;
                }
                ((ObjectNode) it).put("status", ov);
                if (filter == null || filter.equals(ov)) out.add(it);
            }
            if ("0".equals(page)) {
                for (Map.Entry<String, String> e : ps.credStatus.entrySet()) {
                    String cid = e.getKey();
                    if (present.contains(cid) || ps.credSeen.get(cid) == null) continue;
                    if (filter != null && !filter.equals(e.getValue())) continue;
                    ObjectNode copy = ps.credSeen.get(cid).deepCopy();
                    copy.put("status", e.getValue());
                    out.add(copy);
                }
            }
        }
        ArrayNode na = OM.createArrayNode();
        out.forEach(na::add);
        root.set("items", na);
        if (root.has("total") && ("0".equals(page))) root.put("total", na.size());
        return root;
    }

    /** getCredential: the state of the latest participant that listed the credential id (E124). */
    private Response handleGetCredential(Response response, Request req, String credId) {
        JsonNode b = parse(response);
        if (b == null || !b.isObject()) return response;
        String corr = req.getHeaders().getHeader("X-Correlation-Id").isPresent()
                ? req.getHeaders().getHeader("X-Correlation-Id").firstValue() : "";
        String pid = corr.isEmpty() ? null : corrCredToParticipant.get(corr + "|" + credId);
        if (pid == null) pid = credToParticipant.get(credId);
        if (pid == null) return response;
        boolean isDefault = response.getHeaders().getHeader("X-Stub-Default").isPresent();
        PState ps = st(pid);
        ObjectNode o = (ObjectNode) b;
        synchronized (ps) {
            String ov = ps.credStatus.get(credId);
            ObjectNode seen = ps.credSeen.get(credId);
            if (isDefault) {
                if (seen != null) {
                    for (String f : new String[]{"expiryDate", "issuanceDate", "lastStatusChangeDate", "status"}) {
                        if (seen.hasNonNull(f)) o.set(f, seen.get(f));
                    }
                }
                if (o.has("participant") && o.get("participant").isObject()) ((ObjectNode) o.get("participant")).put("id", pid);
            }
            if (ov != null) o.put("status", ov);
        }
        return withBody(response, o);
    }

    private Response handlePatch(Response response, Request req, String credId) {
        JsonNode body = parse(req.getBodyAsString());
        String s = body != null && body.hasNonNull("status") ? body.get("status").asText() : null;
        String corr = req.getHeaders().getHeader("X-Correlation-Id").isPresent()
                ? req.getHeaders().getHeader("X-Correlation-Id").firstValue() : "";
        String pid = corr.isEmpty() ? null : corrCredToParticipant.get(corr + "|" + credId);
        if (pid == null) pid = credToParticipant.get(credId);
        if (pid == null || s == null) return response;
        if (!("SUSPENDED".equals(s) || "REVOKED".equals(s) || "VALID".equals(s))) return response;
        PState ps = st(pid);
        synchronized (ps) {
            String cur = ps.credStatus.get(credId);
            if (cur == null && ps.credSeen.get(credId) != null && ps.credSeen.get(credId).hasNonNull("status")) {
                cur = ps.credSeen.get(credId).get("status").asText();
            }
            if ("REVOKED".equals(cur)) return response;       // final, nothing changes
            ps.credStatus.put(credId, s);
            ObjectNode seen = ps.credSeen.get(credId);
            if (seen != null) seen.put("lastStatusChangeDate", Instant.now().toString());
        }
        JsonNode b = parse(response);
        if (b != null && b.isObject()) {
            ObjectNode o = (ObjectNode) b;
            o.put("status", s);
            o.put("lastStatusChangeDate", Instant.now().toString());
            if (o.has("participant") && o.get("participant").isObject()) ((ObjectNode) o.get("participant")).put("id", pid);
            return withBody(response, o);
        }
        return response;
    }

    // ---- helpers ----

    private static JsonNode parse(Response r) {
        return parse(r.getBodyAsString());
    }

    private static JsonNode parse(String s) {
        if (s == null || s.isEmpty()) return null;
        try {
            return OM.readTree(s);
        } catch (Exception e) {
            return null;
        }
    }

    private static Response withBody(Response r, JsonNode b) {
        if (b == null) return r;
        try {
            return Response.Builder.like(r).but().body(OM.writeValueAsString(b)).build();
        } catch (Exception e) {
            return r;
        }
    }
}
