package eu.simpl.stubs;

import com.github.tomakehurst.wiremock.common.Json;
import com.github.tomakehurst.wiremock.extension.ResponseTransformerV2;
import com.github.tomakehurst.wiremock.http.HttpHeader;
import com.github.tomakehurst.wiremock.http.HttpHeaders;
import com.github.tomakehurst.wiremock.http.QueryParameter;
import com.github.tomakehurst.wiremock.http.Request;
import com.github.tomakehurst.wiremock.http.Response;
import com.github.tomakehurst.wiremock.stubbing.ServeEvent;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Stateful Identity Provider stub (decisions E113, E116, E124): keeps the participant status and each credential
 * status the Offboarding service sets, per participant, and answers them on later reads. Every other answer is
 * what the test set up. Applies to every response under /idp/tier1/v2.
 */
public class IdpState implements ResponseTransformerV2 {
  private static final String BASE = "/idp/tier1/v2";
  private static final Map<String, String> PARTICIPANT_STATUS = new ConcurrentHashMap<>();
  private static final Map<String, Map<String, Object>> PARTICIPANTS = new ConcurrentHashMap<>();
  private static final Map<String, Map<String, Map<String, Object>>> REGISTRY = new ConcurrentHashMap<>();
  private static final Map<String, String> CREDENTIAL_STATUS = new ConcurrentHashMap<>();
  private static final Map<String, String> OWNER = new ConcurrentHashMap<>();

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
    Request req = event.getRequest();
    String url = req.getUrl();
    int q = url.indexOf('?');
    String path = q < 0 ? url : url.substring(0, q);
    if (!path.startsWith(BASE + "/")) {
      return response;
    }
    try {
      synchronized (IdpState.class) {
        return handle(response, req, path.substring(BASE.length()).split("/"), req.getMethod().getName());
      }
    } catch (RuntimeException e) {
      return response;
    }
  }

  private Response handle(Response response, Request req, String[] seg, String method) {
    boolean fallback = response.getHeaders().getHeader("X-Stub-Default").isPresent();
    int status = response.getStatus();
    // seg[0] is "" (leading slash)
    if (seg.length == 3 && seg[1].equals("participants") && method.equals("GET")) {
      return participant(response, seg[2], status);
    }
    if (seg.length == 2 && seg[1].equals("participants") && method.equals("GET") && status == 200) {
      return list(response, req);
    }
    if (seg.length == 4 && seg[1].equals("participants") && seg[3].equals("status")) {
      return method.equals("PUT") ? putStatus(response, req, seg[2], fallback)
          : getStatus(response, seg[2], fallback);
    }
    if (seg.length == 4 && seg[1].equals("participants") && seg[3].equals("credentials") && method.equals("GET")) {
      return credentials(response, req, seg[2], fallback);
    }
    if (seg.length == 3 && seg[1].equals("credentials")) {
      String cid = java.net.URLDecoder.decode(seg[2], java.nio.charset.StandardCharsets.UTF_8);
      return method.equals("PATCH") ? patchCredential(response, req, cid, fallback)
          : getCredential(response, cid, fallback);
    }
    return response;
  }

  @SuppressWarnings("unchecked")
  private static Map<String, Object> obj(String body) {
    if (body == null || body.isBlank()) {
      return null;
    }
    Object o = Json.read(body, Object.class);
    return o instanceof Map ? (Map<String, Object>) o : null;
  }

  private static Response json(Response like, int status, Object body) {
    List<HttpHeader> headers = new ArrayList<>();
    for (HttpHeader h : like.getHeaders().all()) {
      String k = h.key().toLowerCase();
      if (!k.equals("x-stub-default") && !k.equals("content-length") && !k.equals("content-type")) {
        headers.add(h);
      }
    }
    headers.add(new HttpHeader("Content-Type", "application/json"));
    return Response.Builder.like(like).but().status(status).headers(new HttpHeaders(headers))
        .body(Json.write(body)).build();
  }

  @SuppressWarnings("unchecked")
  private Response participant(Response response, String pid, int status) {
    if (status != 200) {
      return response;
    }
    Map<String, Object> body = obj(response.getBodyAsString());
    if (body == null) {
      return response;
    }
    PARTICIPANTS.put(pid, new LinkedHashMap<>(body));
    String stored = PARTICIPANT_STATUS.get(pid);
    if (stored != null) {
      body.put("status", stored);
    }
    if (body.get("agents") instanceof List<?> agents) {
      for (Object a : agents) {
        if (a instanceof Map<?, ?> m && m.get("credentialId") instanceof String cid) {
          String cs = CREDENTIAL_STATUS.get(pid + "|" + cid);
          if (cs != null) {
            ((Map<String, Object>) m).put("credentialStatus", cs);
          }
        }
      }
    }
    return json(response, 200, body);
  }

  @SuppressWarnings("unchecked")
  private Response list(Response response, Request req) {
    Map<String, Object> body = obj(response.getBodyAsString());
    if (body == null || !(body.get("items") instanceof List<?> items)) {
      return response;
    }
    QueryParameter statuses = req.queryParameter("statuses");
    List<String> wanted = statuses != null && statuses.isPresent() ? statuses.values() : List.of();
    List<Object> out = new ArrayList<>();
    for (Object i : items) {
      if (i instanceof Map<?, ?> m) {
        Object id = m.get("id");
        String stored = id == null ? null : PARTICIPANT_STATUS.get(id.toString());
        if (stored != null) {
          ((Map<String, Object>) m).put("status", stored);
        }
        if (wanted.isEmpty() || wanted.contains(String.valueOf(m.get("status")))) {
          out.add(m);
        }
      }
    }
    body.put("items", out);
    return json(response, 200, body);
  }

  private Response getStatus(Response response, String pid, boolean fallback) {
    String stored = PARTICIPANT_STATUS.get(pid);
    if (response.getStatus() == 200 && !fallback) {
      Map<String, Object> body = obj(response.getBodyAsString());
      if (body != null && stored != null) {
        body.put("status", stored);
        return json(response, 200, body);
      }
      return response;
    }
    if (fallback) {
      Map<String, Object> p = PARTICIPANTS.get(pid);
      String s = stored != null ? stored : p == null ? null : String.valueOf(p.get("status"));
      if (s != null) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("id", pid);
        body.put("status", s);
        return json(response, 200, body);
      }
    }
    return response;
  }

  private Response putStatus(Response response, Request req, String pid, boolean fallback) {
    Map<String, Object> update = obj(req.getBodyAsString());
    Object s = update == null ? null : update.get("status");
    if (fallback) {
      Map<String, Object> p = PARTICIPANTS.get(pid);
      if (p == null || s == null) {
        return response;
      }
      PARTICIPANT_STATUS.put(pid, s.toString());
      Map<String, Object> body = new LinkedHashMap<>(p);
      body.put("status", s.toString());
      return json(response, 200, body);
    }
    if (response.getStatus() >= 200 && response.getStatus() < 300 && s != null) {
      PARTICIPANT_STATUS.put(pid, s.toString());
    }
    return response;
  }

  private String effective(String pid, String cid, Map<String, Object> item) {
    String s = CREDENTIAL_STATUS.get(pid + "|" + cid);
    return s != null ? s : String.valueOf(item.get("status"));
  }

  private Response credentials(Response response, Request req, String pid, boolean fallback) {
    Map<String, Map<String, Object>> reg = REGISTRY.computeIfAbsent(pid, k -> new LinkedHashMap<>());
    Map<String, Object> body = fallback ? null : obj(response.getBodyAsString());
    if (!fallback && (response.getStatus() != 200 || body == null || !(body.get("items") instanceof List<?>))) {
      return response;
    }
    if (fallback && !PARTICIPANTS.containsKey(pid) && reg.isEmpty()) {
      return response;
    }
    QueryParameter sp = req.queryParameter("status");
    String wanted = sp != null && sp.isPresent() ? sp.firstValue() : null;
    if (body != null) {
      for (Object i : (List<?>) body.get("items")) {
        if (i instanceof Map<?, ?> m && m.get("credentialId") != null) {
          String cid = m.get("credentialId").toString();
          @SuppressWarnings("unchecked")
          Map<String, Object> item = new LinkedHashMap<>((Map<String, Object>) m);
          if (!reg.containsKey(cid)) {
            reg.put(cid, item);
          }
          OWNER.put(cid, pid);
        }
      }
    } else {
      body = new LinkedHashMap<>();
      body.put("renew", new LinkedHashMap<>());
    }
    List<Object> matching = new ArrayList<>();
    for (Map.Entry<String, Map<String, Object>> e : reg.entrySet()) {
      String eff = effective(pid, e.getKey(), e.getValue());
      if (wanted == null || wanted.equals(eff)) {
        Map<String, Object> item = new LinkedHashMap<>(e.getValue());
        item.put("status", eff);
        matching.add(item);
      }
    }
    int page = intParam(req, "page", 0);
    int size = intParam(req, "pageSize", 10);
    int from = Math.min(matching.size(), page * size);
    int to = Math.min(matching.size(), from + size);
    body.put("items", new ArrayList<>(matching.subList(from, to)));
    body.put("page", page);
    body.put("pageSize", size);
    body.put("total", matching.size());
    return json(response, 200, body);
  }

  private static int intParam(Request req, String name, int def) {
    try {
      QueryParameter p = req.queryParameter(name);
      return p != null && p.isPresent() ? Math.max(0, Integer.parseInt(p.firstValue())) : def;
    } catch (RuntimeException e) {
      return def;
    }
  }

  private Map<String, Object> credentialBody(String pid, String cid, String status) {
    Map<String, Object> item = REGISTRY.getOrDefault(pid, Map.of()).get(cid);
    Map<String, Object> body = new LinkedHashMap<>();
    body.put("credentialId", cid);
    body.put("status", status);
    body.put("issuanceDate", item != null && item.get("issuanceDate") != null ? item.get("issuanceDate")
        : "2026-01-01T00:00:00Z");
    body.put("expiryDate", item != null && item.get("expiryDate") != null ? item.get("expiryDate")
        : "2070-01-01T00:00:00Z");
    body.put("lastStatusChangeDate", java.time.Instant.now().toString());
    Map<String, Object> p = new LinkedHashMap<>();
    p.put("id", pid);
    Map<String, Object> known = PARTICIPANTS.get(pid);
    if (known != null) {
      for (String k : List.of("organization", "creationTimestamp", "updateTimestamp", "tierOnePublicKey")) {
        if (known.get(k) != null) {
          p.put(k, known.get(k));
        }
      }
    }
    body.put("participant", p);
    return body;
  }

  private Response getCredential(Response response, String cid, boolean fallback) {
    String pid = OWNER.get(cid);
    if (pid == null) {
      return response;
    }
    Map<String, Object> item = REGISTRY.getOrDefault(pid, Map.of()).get(cid);
    if (fallback) {
      return item == null ? response : json(response, 200, credentialBody(pid, cid, effective(pid, cid, item)));
    }
    String stored = CREDENTIAL_STATUS.get(pid + "|" + cid);
    Map<String, Object> body = obj(response.getBodyAsString());
    if (response.getStatus() == 200 && body != null && stored != null) {
      body.put("status", stored);
      return json(response, 200, body);
    }
    return response;
  }

  private Response patchCredential(Response response, Request req, String cid, boolean fallback) {
    String pid = OWNER.get(cid);
    Map<String, Object> update = obj(req.getBodyAsString());
    Object s = update == null ? null : update.get("status");
    if (pid == null || s == null) {
      return response;
    }
    Map<String, Object> item = REGISTRY.getOrDefault(pid, Map.of()).get(cid);
    String current = item == null ? CREDENTIAL_STATUS.get(pid + "|" + cid) : effective(pid, cid, item);
    boolean ok = fallback || (response.getStatus() >= 200 && response.getStatus() < 300);
    if (ok && !"REVOKED".equals(current)) {
      CREDENTIAL_STATUS.put(pid + "|" + cid, s.toString());
    }
    if (fallback) {
      String now = "REVOKED".equals(current) ? current : s.toString();
      return json(response, 200, credentialBody(pid, cid, now));
    }
    return response;
  }
}
