package eu.simpl.stubs;

import com.github.tomakehurst.wiremock.common.Json;
import com.github.tomakehurst.wiremock.extension.ResponseTransformerV2;
import com.github.tomakehurst.wiremock.extension.StubLifecycleListener;
import com.github.tomakehurst.wiremock.http.Response;
import com.github.tomakehurst.wiremock.stubbing.ServeEvent;
import com.github.tomakehurst.wiremock.stubbing.StubMapping;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Decision E113: the Identity Provider stub keeps the participant status the service sets. A PUT of
 * /participants/{id}/status that the stub answers 200 records the status; later reads of the participant
 * (single, status, list) show it. A stub mapping created or edited for that participant clears it, so a
 * test that sets a status itself gets what it set.
 */
public class StatusKeeper implements ResponseTransformerV2, StubLifecycleListener {

    private static final String BASE = "/idp/tier1/v2/participants";
    private static final Pattern ONE = Pattern.compile("^" + BASE + "/([0-9a-fA-F-]{36})(/status)?$");
    private static final Pattern UUID = Pattern.compile("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}");
    private static final Map<String, String[]> STATUS = new ConcurrentHashMap<>();

    @Override
    public String getName() {
        return "status-keeper";
    }

    @Override
    public boolean applyGlobally() {
        return true;
    }

    @Override
    public Response transform(Response response, ServeEvent event) {
        String path = event.getRequest().getUrl();
        int q = path.indexOf('?');
        if (q >= 0) {
            path = path.substring(0, q);
        }
        String method = event.getRequest().getMethod().getName();
        try {
            Matcher m = ONE.matcher(path);
            if (m.matches()) {
                String id = m.group(1).toLowerCase();
                boolean statusPath = m.group(2) != null;
                if ("PUT".equals(method) && statusPath && response.getStatus() == 200) {
                    Map<?, ?> body = Json.read(event.getRequest().getBodyAsString(), Map.class);
                    Object s = body.get("status");
                    if (s instanceof String text) {
                        STATUS.put(id, new String[] {text, Instant.now().toString()});
                    }
                    return response;
                }
                if ("GET".equals(method) && response.getStatus() == 200 && STATUS.containsKey(id)) {
                    return patch(response, body -> apply(body, id));
                }
            } else if ("GET".equals(method) && path.equals(BASE) && response.getStatus() == 200 && !STATUS.isEmpty()) {
                return patch(response, body -> {
                    Object items = body.get("items");
                    if (items instanceof List<?> list) {
                        for (Object item : list) {
                            if (item instanceof Map<?, ?> p && p.get("id") instanceof String id) {
                                apply(p, id.toLowerCase());
                            }
                        }
                    }
                });
            }
        } catch (RuntimeException e) {
            return response;
        }
        return response;
    }

    @SuppressWarnings("unchecked")
    private static void apply(Map<?, ?> body, String id) {
        String[] kept = STATUS.get(id);
        if (kept != null && body.containsKey("status")) {
            ((Map<String, Object>) body).put("status", kept[0]);
            if (body.containsKey("statusChangeTimestamp")) {
                ((Map<String, Object>) body).put("statusChangeTimestamp", kept[1]);
            }
        }
    }

    private static Response patch(Response response, java.util.function.Consumer<Map<?, ?>> change) {
        String text = response.getBodyAsString();
        if (text == null || text.isBlank()) {
            return response;
        }
        Map<?, ?> body = Json.read(text, Map.class);
        change.accept(body);
        return Response.Builder.like(response).but().body(Json.write(body)).build();
    }

    private static void forget(StubMapping stub) {
        if (stub == null) {
            return;
        }
        Matcher m = UUID.matcher(Json.write(stub.getRequest()));
        while (m.find()) {
            STATUS.remove(m.group().toLowerCase());
        }
    }

    @Override
    public void afterStubCreated(StubMapping stub) {
        forget(stub);
    }

    @Override
    public void afterStubEdited(StubMapping oldStub, StubMapping newStub) {
        forget(oldStub);
        forget(newStub);
    }

    @Override
    public void afterStubRemoved(StubMapping stub) {
        forget(stub);
    }

    @Override
    public void afterStubsReset() {
        STATUS.clear();
    }
}
