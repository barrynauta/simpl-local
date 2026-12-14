package eu.europa.ec.simpl.offboarding.stubs;

import com.github.tomakehurst.wiremock.common.Json;
import com.github.tomakehurst.wiremock.extension.Parameters;
import com.github.tomakehurst.wiremock.extension.ResponseTransformerV2;
import com.github.tomakehurst.wiremock.extension.ServeEventListener;
import com.github.tomakehurst.wiremock.http.Response;
import com.github.tomakehurst.wiremock.stubbing.ServeEvent;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * State of the Identity Provider stub (E113, E116, E124). Remembers the participant status the service set with a
 * successful PUT and each credential status it changed with a successful PATCH, and answers them on later reads.
 * Everything else answers what the mappings say. A credential id shown by a participant first seen later is a
 * fresh credential of that participant; an earlier participant never takes it back.
 */
public class StubState implements ResponseTransformerV2, ServeEventListener {

    private static final String IDP = "/idp/tier1/v2";
    private static final Pattern PARTICIPANT = Pattern.compile(IDP + "/participants/([^/?]+)");
    private static final Pattern STATUS = Pattern.compile(IDP + "/participants/([^/?]+)/status");
    private static final Pattern CREDENTIALS = Pattern.compile(IDP + "/participants/([^/?]+)/credentials");
    private static final Pattern LIST = Pattern.compile(IDP + "/participants");
    private static final Pattern CREDENTIAL = Pattern.compile(IDP + "/credentials/([^/?]+)");
    private static final List<String> ORDER = List.of("ACTIVE", "OFFBOARDING", "OFFBOARDED");

    private final Map<String, String> participantStatus = new ConcurrentHashMap<>();
    private final Map<String, Long> firstSeen = new ConcurrentHashMap<>();
    private final Map<String, String> owner = new ConcurrentHashMap<>();
    private final Map<String, String> credentialStatus = new ConcurrentHashMap<>();
    private final Map<String, Map<String, Object>> credentialItem = new ConcurrentHashMap<>();
    private final AtomicLong sequence = new AtomicLong();
    /** Ids the mappings themselves listed, per participant and wanted status, over all pages served so far. */
    private final Map<String, java.util.Set<String>> mappedFor = new ConcurrentHashMap<>();
    /** Credential ids listed by more than one participant (the load test shares one id); never refused as revoked. */
    private final java.util.Set<String> shared = ConcurrentHashMap.newKeySet();

    @Override
    public String getName() {
        return "offboarding-stub-state";
    }

    @Override
    public boolean applyGlobally() {
        return true;
    }

    private long seen(String participant) {
        return firstSeen.computeIfAbsent(participant, p -> sequence.incrementAndGet());
    }

    @Override
    public void afterComplete(ServeEvent event, Parameters parameters) {
        String method = event.getRequest().getMethod().getName();
        String path = path(event.getRequest().getUrl());
        int status = event.getResponse().getStatus();
        if (status < 200 || status > 299) {
            return;
        }
        Matcher m;
        if ("PUT".equals(method) && (m = STATUS.matcher(path)).matches()) {
            String value = field(event.getRequest().getBodyAsString(), "status");
            if (value != null) {
                participantStatus.put(m.group(1), value);
            }
        } else if ("PATCH".equals(method) && (m = CREDENTIAL.matcher(path)).matches()) {
            String value = field(event.getRequest().getBodyAsString(), "status");
            if (value != null) {
                credentialStatus.put(m.group(1), value);
            }
        }
    }

    @Override
    @SuppressWarnings("unchecked")
    public Response transform(Response response, ServeEvent event) {
        try {
            String method = event.getRequest().getMethod().getName();
            String path = path(event.getRequest().getUrl());
            Matcher m;
            if ("PATCH".equals(method) && (m = CREDENTIAL.matcher(path)).matches()) {
                String wanted = field(event.getRequest().getBodyAsString(), "status");
                if (ok(response) && "REVOKED".equals(wanted) && !shared.contains(m.group(1))
                        && "REVOKED".equals(credentialStatus.get(m.group(1)))) {
                    return Response.Builder.like(response).but().status(409)
                            .body("{\"title\":\"Credential already revoked\",\"status\":409}").build();
                }
                return response;
            }
            if (!"GET".equals(method)) {
                return response;
            }
            if ((m = STATUS.matcher(path)).matches()) {
                return ok(response) ? patchStatus(response, m.group(1)) : response;
            }
            if ((m = CREDENTIALS.matcher(path)).matches()) {
                return ok(response)
                        ? credentialList(response, m.group(1), query(event, "status"), query(event, "pageSize"))
                        : response;
            }
            if ((m = CREDENTIAL.matcher(path)).matches()) {
                return credential(response, m.group(1));
            }
            if ((m = PARTICIPANT.matcher(path)).matches()) {
                seen(m.group(1));
                return ok(response) ? patchStatus(response, m.group(1)) : response;
            }
            if (LIST.matcher(path).matches() && ok(response)) {
                Map<String, Object> body = Json.read(response.getBodyAsString(), Map.class);
                Object items = body.get("items");
                if (items instanceof List<?> list) {
                    for (Object item : list) {
                        if (item instanceof Map<?, ?> p && p.get("id") instanceof String id) {
                            String recorded = participantStatus.get(id);
                            if (recorded != null && later(recorded, (String) p.get("status"))) {
                                ((Map<String, Object>) p).put("status", recorded);
                            }
                        }
                    }
                    return Response.Builder.like(response).but().body(Json.write(body)).build();
                }
            }
        } catch (RuntimeException e) {
            return response;
        }
        return response;
    }

    @SuppressWarnings("unchecked")
    private Response patchStatus(Response response, String participant) {
        String recorded = participantStatus.get(participant);
        if (recorded == null) {
            return response;
        }
        Map<String, Object> body = Json.read(response.getBodyAsString(), Map.class);
        if (later(recorded, (String) body.get("status"))) {
            body.put("status", recorded);
            return Response.Builder.like(response).but().body(Json.write(body)).build();
        }
        return response;
    }

    @SuppressWarnings("unchecked")
    private Response credentialList(Response response, String participant, String wanted, String pageSizeParam) {
        int pageSize = 100;
        try {
            if (pageSizeParam != null) {
                pageSize = Integer.parseInt(pageSizeParam);
            }
        } catch (NumberFormatException e) {
            // keep the default
        }
        java.util.Set<String> mappedIds =
                mappedFor.computeIfAbsent(participant + "|" + wanted, k -> ConcurrentHashMap.newKeySet());
        long mine = seen(participant);
        Map<String, Object> body = Json.read(response.getBodyAsString(), Map.class);
        if (!(body.get("items") instanceof List<?> items)) {
            return response;
        }
        List<Object> result = new ArrayList<>();
        java.util.Set<String> listed = new java.util.HashSet<>();
        for (Object raw : items) {
            if (!(raw instanceof Map<?, ?> item) || !(item.get("credentialId") instanceof String id)) {
                result.add(raw);
                continue;
            }
            String previous = owner.get(id);
            if (previous != null && !previous.equals(participant)) {
                shared.add(id);
            }
            if (previous == null) {
                owner.put(id, participant);
            } else if (!previous.equals(participant) && mine > firstSeen.getOrDefault(previous, 0L)) {
                owner.put(id, participant);
                credentialStatus.remove(id);
            }
            credentialItem.put(id, new LinkedHashMap<>((Map<String, Object>) item));
            listed.add(id);
            mappedIds.add(id);
            String mapped = (String) item.get("status");
            String effective = effective(id, mapped, participant);
            if (wanted == null || wanted.equals(effective)) {
                Map<String, Object> copy = new LinkedHashMap<>((Map<String, Object>) item);
                copy.put("status", effective);
                result.add(copy);
            }
        }
        // Credentials changed into the wanted status but listed elsewhere by the mappings go on the last page only
        // (fewer items than pageSize), never twice, and never beyond pageSize (operator patch 12 Dec 2026).
        boolean lastPage = items.size() < pageSize;
        for (Map.Entry<String, String> e : credentialStatus.entrySet()) {
            String id = e.getKey();
            if (lastPage && result.size() < pageSize && !mappedIds.contains(id) && !listed.contains(id)
                    && participant.equals(owner.get(id)) && e.getValue().equals(wanted)) {
                Map<String, Object> copy = new LinkedHashMap<>(credentialItem.getOrDefault(id, Map.of()));
                copy.put("credentialId", id);
                copy.put("status", wanted);
                result.add(copy);
            }
        }
        body.put("items", result);
        return Response.Builder.like(response).but().body(Json.write(body)).build();
    }

    @SuppressWarnings("unchecked")
    private Response credential(Response response, String id) {
        String recorded = credentialStatus.get(id);
        if (recorded == null) {
            return response;
        }
        if (!ok(response)) {
            if (response.getStatus() == 404) {
                Map<String, Object> body = new LinkedHashMap<>(credentialItem.getOrDefault(id, Map.of()));
                body.put("credentialId", id);
                body.put("status", recorded);
                return Response.Builder.like(response).but().status(200).body(Json.write(body)).build();
            }
            return response;
        }
        Map<String, Object> body = Json.read(response.getBodyAsString(), Map.class);
        body.put("status", effective(id, (String) body.get("status"), owner.get(id)));
        return Response.Builder.like(response).but().body(Json.write(body)).build();
    }

    /** A final status in the mapping wins; otherwise what the service changed. */
    private String effective(String id, String mapped, String participant) {
        if ("REVOKED".equals(mapped) || "EXPIRED".equals(mapped)) {
            return mapped;
        }
        String recorded = credentialStatus.get(id);
        return recorded != null && (participant == null || participant.equals(owner.get(id))) ? recorded : mapped;
    }

    private static boolean later(String recorded, String mapped) {
        return ORDER.indexOf(recorded) > ORDER.indexOf(mapped);
    }

    private static boolean ok(Response response) {
        return response.getStatus() >= 200 && response.getStatus() < 300;
    }

    private static String path(String url) {
        int q = url.indexOf('?');
        return q < 0 ? url : url.substring(0, q);
    }

    private static String query(ServeEvent event, String name) {
        var values = event.getRequest().queryParameter(name);
        return values.isPresent() ? values.firstValue() : null;
    }

    @SuppressWarnings("unchecked")
    private static String field(String json, String name) {
        try {
            Object value = Json.read(json, Map.class).get(name);
            return value instanceof String s ? s : null;
        } catch (RuntimeException e) {
            return null;
        }
    }
}
