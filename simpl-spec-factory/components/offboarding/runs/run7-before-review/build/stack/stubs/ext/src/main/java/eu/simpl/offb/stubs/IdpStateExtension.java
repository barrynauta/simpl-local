package eu.simpl.offb.stubs;

import com.github.tomakehurst.wiremock.common.Json;
import com.github.tomakehurst.wiremock.extension.ResponseTransformerV2;
import com.github.tomakehurst.wiremock.http.QueryParameter;
import com.github.tomakehurst.wiremock.http.Request;
import com.github.tomakehurst.wiremock.http.Response;
import com.github.tomakehurst.wiremock.stubbing.ServeEvent;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Makes the Identity Provider Tier 1 stub stateful (decisions E113, E116, E124). It post-processes the answer a
 * mapping (default or test mapping) produced, after response templating, and keeps state in memory:
 * the participant status set with PUT /participants/{id}/status, and the credential status set with
 * PATCH /credentials/{id}, per owning participant. The request journal is not touched.
 */
public class IdpStateExtension implements ResponseTransformerV2 {

    private static final String PREFIX = "/idp/tier1/v2";

    private final Map<String, String> participantStatus = new LinkedHashMap<>();
    private final Map<String, String> credOwner = new LinkedHashMap<>();
    private final Map<String, String> credStatus = new LinkedHashMap<>();   // owner|cid -> status
    private final Map<String, String> credItem = new LinkedHashMap<>();     // owner|cid -> last seen item json
    private final Set<String> retired = new HashSet<>();                    // owner|cid that lost the id to another participant

    @Override
    public String getName() {
        return "idp-state";
    }

    @Override
    public boolean applyGlobally() {
        return true;
    }

    @Override
    public Response transform(Response response, ServeEvent serveEvent) {
        try {
            Request req = serveEvent.getRequest();
            String url = req.getUrl();
            int q = url.indexOf('?');
            String path = q >= 0 ? url.substring(0, q) : url;
            if (!path.startsWith(PREFIX + "/")) {
                return response;
            }
            int st = response.getStatus();
            String method = req.getMethod().getName().toUpperCase(Locale.ROOT);
            String[] seg = path.substring(PREFIX.length() + 1).split("/");
            if (st == 404 && method.equals("GET") && seg.length == 2 && seg[0].equals("credentials")
                    && response.getHeaders().getHeader("X-Idp-Fallback").isPresent()) {
                synchronized (this) {
                    return fallbackCredential(response, seg[1]);
                }
            }
            if (st < 200 || st > 299) {
                return response;
            }
            synchronized (this) {
                return route(response, req, method, seg);
            }
        } catch (RuntimeException e) {
            System.err.println("idp-state: " + e);
            return response;
        }
    }

    // ---- routing -------------------------------------------------------------------------------------------

    private Response route(Response response, Request req, String method, String[] seg) {
        if (seg[0].equals("participants")) {
            if (seg.length == 3 && seg[2].equals("status")) {
                String p = key(seg[1]);
                if (method.equals("PUT")) {
                    Object body = parse(req.getBodyAsString());
                    String s = body instanceof Map<?, ?> m && m.get("status") instanceof String v ? v : null;
                    if (s != null) {
                        participantStatus.put(p, s);
                    }
                    return patchBody(response, o -> patchParticipant(o, p, false));
                }
                if (method.equals("GET")) {
                    return patchBody(response, o -> setStatus(o, p));
                }
            } else if (seg.length == 2 && method.equals("GET")) {
                String p = key(seg[1]);
                return patchBody(response, o -> patchParticipant(o, p, true));
            } else if (seg.length == 1 && method.equals("GET")) {
                return patchBody(response, o -> {
                    if (o instanceof Map<?, ?> m && m.get("items") instanceof List<?> items) {
                        for (Object it : items) {
                            if (it instanceof Map<?, ?> im && im.get("id") instanceof String id) {
                                patchParticipant(it, key(id), true);
                            }
                        }
                    }
                });
            } else if (seg.length == 3 && seg[2].equals("credentials") && method.equals("GET")) {
                String p = key(seg[1]);
                QueryParameter sp = req.queryParameter("status");
                String filter = sp != null && sp.isPresent() ? sp.firstValue() : null;
                QueryParameter pg = req.queryParameter("page");
                boolean first = pg == null || !pg.isPresent() || pg.firstValue().equals("0");
                return patchBody(response, o -> patchCredentialList(o, p, filter, first));
            }
        } else if (seg[0].equals("credentials") && seg.length == 2) {
            String c = seg[1];
            if (method.equals("GET")) {
                return patchBody(response, o -> patchSingleCredential(o, c, null));
            }
            if (method.equals("PATCH")) {
                Object body = parse(req.getBodyAsString());
                String s = body instanceof Map<?, ?> m && m.get("status") instanceof String v ? v : null;
                return patchBody(response, o -> patchSingleCredential(o, c, s));
            }
        }
        return response;
    }

    // ---- participants --------------------------------------------------------------------------------------

    private void setStatus(Object o, String p) {
        String s = participantStatus.get(p);
        if (s != null && o instanceof Map<?, ?>) {
            map(o).put("status", s);
        }
    }

    private void patchParticipant(Object o, String p, boolean withCredentials) {
        if (!(o instanceof Map<?, ?>)) {
            return;
        }
        Map<String, Object> m = map(o);
        setStatus(o, p);
        if (m.get("agents") instanceof List<?> agents) {
            for (Object a : agents) {
                if (a instanceof Map<?, ?>) {
                    Map<String, Object> am = map(a);
                    if (am.get("credentialId") instanceof String cid) {
                        claim(p, cid);
                        String s = credStatus.get(p + "|" + cid);
                        if (s != null && !retired.contains(p + "|" + cid)) {
                            am.put("credentialStatus", s);
                        }
                        if (owns(p, cid) && !credItem.containsKey(p + "|" + cid)
                                && am.get("credentialStatus") instanceof String cs) {
                            credItem.put(p + "|" + cid, Json.write(synthItem(p, cid, cs, new ArrayList<>())));
                        }
                    }
                }
            }
        }
        if (m.get("credential") instanceof Map<?, ?> cr && cr.get("credentialId") instanceof String cid) {
            claim(p, cid);
            String s = credStatus.get(p + "|" + cid);
            if (s != null && !retired.contains(p + "|" + cid)) {
                map(cr).put("status", s);
            }
        }
    }

    // ---- credentials ---------------------------------------------------------------------------------------

    /** Ownership rule of E124: the id belongs to the last participant that showed it; the old one never takes it back. */
    private void claim(String owner, String cid) {
        String prev = credOwner.get(cid);
        if (owner.equals(prev)) {
            return;
        }
        if (retired.contains(owner + "|" + cid)) {
            return;
        }
        if (prev != null) {
            retired.add(prev + "|" + cid);
            credStatus.remove(prev + "|" + cid);
            credItem.remove(prev + "|" + cid);
        }
        credOwner.put(cid, owner);
        credStatus.remove(owner + "|" + cid);
    }

    private boolean owns(String owner, String cid) {
        return owner.equals(credOwner.get(cid));
    }

    private void patchItem(Map<String, Object> item, String owner) {
        if (!(item.get("credentialId") instanceof String cid)) {
            return;
        }
        claim(owner, cid);
        if (!owns(owner, cid)) {
            return;
        }
        String s = credStatus.get(owner + "|" + cid);
        if (s != null) {
            item.put("status", s);
        }
        credItem.put(owner + "|" + cid, Json.write(item));
    }

    private void patchCredentialList(Object o, String p, String filter, boolean first) {
        if (!(o instanceof Map<?, ?>)) {
            return;
        }
        Map<String, Object> m = map(o);
        if (!(m.get("items") instanceof List<?> raw)) {
            return;
        }
        List<Object> items = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        boolean changed = false;
        for (Object it : raw) {
            if (it instanceof Map<?, ?>) {
                Map<String, Object> im = map(it);
                patchItem(im, p);
                if (im.get("credentialId") instanceof String cid) {
                    seen.add(cid);
                    String rem = owns(p, cid) ? credStatus.get(p + "|" + cid) : null;
                    if (filter != null && rem != null && !rem.equals(filter)) {
                        changed = true;
                        continue;
                    }
                }
            }
            items.add(it);
        }
        if (filter != null && first) {
            for (Map.Entry<String, String> e : new ArrayList<>(credStatus.entrySet())) {
                String k = e.getKey();
                if (!k.startsWith(p + "|") || !e.getValue().equals(filter)) {
                    continue;
                }
                String cid = k.substring(p.length() + 1);
                if (seen.contains(cid) || !owns(p, cid)) {
                    continue;
                }
                Map<String, Object> synth = synthItem(p, cid, filter, items);
                items.add(synth);
                changed = true;
            }
        }
        if (changed) {
            m.put("items", items);
            if (m.containsKey("total")) {
                m.put("total", items.size());
            }
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> synthItem(String p, String cid, String status, List<Object> existing) {
        String snap = credItem.get(p + "|" + cid);
        Map<String, Object> item = snap != null ? (Map<String, Object>) Json.read(snap, Object.class) : null;
        if (item == null && !existing.isEmpty() && existing.get(0) instanceof Map<?, ?> ex) {
            item = (Map<String, Object>) Json.read(Json.write(ex), Object.class);
        }
        if (item == null) {
            item = new LinkedHashMap<>();
            item.put("issuanceDate", "2026-01-01T00:00:00Z");
            item.put("expiryDate", "2036-01-01T00:00:00Z");
            Map<String, Object> part = new LinkedHashMap<>();
            part.put("id", p);
            part.put("organization", "Default Test Organization");
            part.put("creationTimestamp", "2026-01-01T00:00:00Z");
            part.put("updateTimestamp", "2026-01-01T00:00:00Z");
            item.put("participant", part);
        }
        item.put("credentialId", cid);
        item.put("status", status);
        item.put("lastStatusChangeDate", java.time.Instant.now().toString());
        return item;
    }

    private void patchSingleCredential(Object o, String cid, String newStatus) {
        if (!(o instanceof Map<?, ?>)) {
            return;
        }
        Map<String, Object> m = map(o);
        // the remembered owner wins; the participant in the answer is used only for an id not seen before
        String owner = credOwner.get(cid);
        if (owner == null && m.get("participant") instanceof Map<?, ?> pm && pm.get("id") instanceof String id) {
            owner = key(id);
        }
        if (owner == null) {
            return;
        }
        if (m.get("credentialId") == null) {
            m.put("credentialId", cid);
        }
        claim(owner, cid);
        if (!owns(owner, cid)) {
            return;
        }
        if (newStatus != null) {
            String cur = credStatus.get(owner + "|" + cid);
            String shown = m.get("status") instanceof String s ? s : null;
            boolean wasRevoked = "REVOKED".equals(cur);
            if (!wasRevoked) {
                credStatus.put(owner + "|" + cid, newStatus);
            }
            m.put("status", credStatus.get(owner + "|" + cid));
            if (shown == null) {
                shown = cur;
            }
        } else if ("REVOKED".equals(m.get("status"))) {
            // a test mapping that answers REVOKED on the read (revoked by someone else, E116) wins: REVOKED is final
            credStatus.put(owner + "|" + cid, "REVOKED");
        } else {
            String s = credStatus.get(owner + "|" + cid);
            if (s != null) {
                m.put("status", s);
            }
        }
        credItem.put(owner + "|" + cid, Json.write(m));
    }

    /** GET /credentials/{id} with no test mapping: answer from what lists and participants showed (backend writer request). */
    private Response fallbackCredential(Response notFound, String cid) {
        String owner = credOwner.get(cid);
        if (owner == null) {
            return notFound;
        }
        String snap = credItem.get(owner + "|" + cid);
        if (snap == null) {
            return notFound;
        }
        Map<String, Object> item = map(Json.read(snap, Object.class));
        String s = credStatus.get(owner + "|" + cid);
        if (s != null) {
            item.put("status", s);
        }
        if (item.get("status") == null) {
            item.put("status", "VALID");
        }
        return Response.Builder.like(notFound).but().status(200)
                .headers(new com.github.tomakehurst.wiremock.http.HttpHeaders(
                        com.github.tomakehurst.wiremock.http.HttpHeader.httpHeader("Content-Type", "application/json")))
                .body(Json.write(item)).build();
    }

    // ---- helpers -------------------------------------------------------------------------------------------

    private static String key(String id) {
        return id.toLowerCase(Locale.ROOT);
    }

    private static Object parse(String body) {
        try {
            return body == null || body.isBlank() ? null : Json.read(body, Object.class);
        } catch (RuntimeException e) {
            return null;
        }
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> map(Object o) {
        return (Map<String, Object>) o;
    }

    private Response patchBody(Response response, java.util.function.Consumer<Object> fn) {
        String body = response.getBodyAsString();
        Object o = parse(body);
        if (o == null) {
            return response;
        }
        fn.accept(o);
        return Response.Builder.like(response).but().body(Json.write(o)).build();
    }
}
