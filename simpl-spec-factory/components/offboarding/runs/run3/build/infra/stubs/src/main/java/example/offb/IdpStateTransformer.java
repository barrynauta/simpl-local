package example.offb;

import static com.github.tomakehurst.wiremock.http.HttpHeader.httpHeader;

import com.github.tomakehurst.wiremock.extension.ResponseTransformerV2;
import com.github.tomakehurst.wiremock.extension.requestfilter.RequestFilterAction;
import com.github.tomakehurst.wiremock.extension.requestfilter.StubRequestFilterV2;
import com.github.tomakehurst.wiremock.client.ResponseDefinitionBuilder;
import com.github.tomakehurst.wiremock.http.HttpHeaders;
import com.github.tomakehurst.wiremock.http.Request;
import com.github.tomakehurst.wiremock.http.Response;
import com.github.tomakehurst.wiremock.stubbing.ServeEvent;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import wiremock.com.fasterxml.jackson.databind.JsonNode;
import wiremock.com.fasterxml.jackson.databind.ObjectMapper;
import wiremock.com.fasterxml.jackson.databind.node.ArrayNode;
import wiremock.com.fasterxml.jackson.databind.node.ObjectNode;

/**
 * Global WireMock response transformer that gives the tier-1 identity-provider stub a small,
 * in-process memory of participant and credential status changes. Only paths below
 * /idp/tier1/v2 are touched. All state is guarded by one lock and lost on restart.
 */
public class IdpStateTransformer implements ResponseTransformerV2, StubRequestFilterV2 {

  private static final String PFX = "/idp/tier1/v2/";
  private static final ObjectMapper M = new ObjectMapper();

  private final Object lock = new Object();
  private final Map<String, String> participantStatus = new HashMap<>();
  private final Map<String, String> credentialStatus = new HashMap<>();
  private final Map<String, ObjectNode> credentialItems = new HashMap<>();
  private final Map<String, List<String>> credentialsByParticipant = new HashMap<>();
  private final Map<String, JsonNode> renewByParticipant = new HashMap<>();

  @Override
  public String getName() {
    return "offb-idp-state";
  }

  @Override
  public boolean applyGlobally() {
    return true;
  }

  /** Answers registered credential reads even when no stub mapping matches the request. */
  @Override
  public RequestFilterAction filter(Request req, ServeEvent serveEvent) {
    String url = req.getUrl();
    int q = url.indexOf('?');
    String path = q >= 0 ? url.substring(0, q) : url;
    if (!path.startsWith(PFX) || !req.getMethod().getName().equals("GET")) {
      return RequestFilterAction.continueWith(req);
    }
    String[] s = path.substring(PFX.length()).replaceAll("/+$", "").split("/");
    try {
      synchronized (lock) {
        JsonNode body = null;
        if (s.length == 3 && s[0].equals("participants") && s[2].equals("credentials")
            && req.queryParameter("status").isPresent()) {
          body = listFor(req, s[1], req.queryParameter("status").firstValue(), renewByParticipant.get(s[1]));
        } else if (s.length == 2 && s[0].equals("credentials")) {
          body = itemFor(s[1]);
        }
        if (body != null) {
          return RequestFilterAction.stopWith(
              ResponseDefinitionBuilder.responseDefinition()
                  .withStatus(200)
                  .withHeader("Content-Type", "application/json")
                  .withBody(M.writeValueAsString(body))
                  .build());
        }
      }
    } catch (Exception e) {
      // fall through to normal matching
    }
    return RequestFilterAction.continueWith(req);
  }

  @Override
  public Response transform(Response response, ServeEvent serveEvent) {
    Request req = serveEvent.getRequest();
    String url = req.getUrl();
    int q = url.indexOf('?');
    String path = q >= 0 ? url.substring(0, q) : url;
    if (!path.startsWith(PFX)) {
      return response;
    }
    String[] s = path.substring(PFX.length()).replaceAll("/+$", "").split("/");
    String m = req.getMethod().getName();
    try {
      synchronized (lock) {
        return handle(response, req, s, m);
      }
    } catch (Exception e) {
      return response;
    }
  }

  private Response handle(Response response, Request req, String[] s, String m) throws Exception {
    boolean ok2xx = response.getStatus() / 100 == 2;

    if (s.length == 3 && s[0].equals("participants") && s[2].equals("status")
        && m.equals("PUT") && ok2xx) {
      JsonNode b = readOrNull(req.getBodyAsString());
      if (b != null && b.hasNonNull("status")) {
        participantStatus.put(s[1], b.get("status").asText());
      }
      return response;
    }

    if (s.length == 2 && s[0].equals("credentials") && m.equals("PATCH") && ok2xx) {
      JsonNode b = readOrNull(req.getBodyAsString());
      if (b != null && b.hasNonNull("status")) {
        credentialStatus.put(s[1], b.get("status").asText());
      }
      return response;
    }

    if (!m.equals("GET")) {
      return response;
    }

    if (s[0].equals("participants")) {
      if ((s.length == 2 || (s.length == 3 && s[2].equals("status")))) {
        JsonNode root = ok200Json(response);
        String st = participantStatus.get(s[1]);
        if (root != null && root.isObject() && st != null) {
          ((ObjectNode) root).put("status", st);
          return json(response, root);
        }
        return response;
      }
      if (s.length == 1) {
        JsonNode root = ok200Json(response);
        if (root == null) {
          return response;
        }
        boolean changed = false;
        List<JsonNode> items = new ArrayList<>();
        if (root.isArray()) {
          root.forEach(items::add);
        } else {
          Iterator<JsonNode> it = root.elements();
          while (it.hasNext()) {
            JsonNode n = it.next();
            if (n.isArray()) {
              n.forEach(items::add);
            }
          }
        }
        for (JsonNode item : items) {
          if (item.isObject() && item.hasNonNull("id")) {
            String st = participantStatus.get(item.get("id").asText());
            if (st != null) {
              ((ObjectNode) item).put("status", st);
              changed = true;
            }
          }
        }
        return changed ? json(response, root) : response;
      }
      if (s.length == 3 && s[2].equals("credentials")) {
        return credentialList(response, req, s[1]);
      }
      return response;
    }

    if (s[0].equals("credentials") && s.length == 2) {
      JsonNode item = itemFor(s[1]);
      if (item != null) {
        return json(response, item, 200);
      }
    }
    return response;
  }

  private Response credentialList(Response response, Request req, String pid) throws Exception {
    String qStatus = req.queryParameter("status").isPresent()
        ? req.queryParameter("status").firstValue() : null;
    JsonNode root = ok200Json(response);
    JsonNode renew = null;
    if (root != null) {
      List<JsonNode> items = new ArrayList<>();
      if (root.isArray()) {
        root.forEach(items::add);
      } else {
        if (root.has("items") && root.get("items").isArray()) {
          root.get("items").forEach(items::add);
        }
        renew = root.get("renew");
      }
      for (JsonNode item : items) {
        if (item.isObject() && item.hasNonNull("credentialId")) {
          String cid = item.get("credentialId").asText();
          if (!credentialStatus.containsKey(cid)) {
            String st = item.hasNonNull("status") ? item.get("status").asText() : qStatus;
            if (st != null) {
              credentialStatus.put(cid, st);
            }
          }
          if (!credentialItems.containsKey(cid)) {
            credentialItems.put(cid, ((ObjectNode) item).deepCopy());
          }
          List<String> list = credentialsByParticipant.computeIfAbsent(pid, k -> new ArrayList<>());
          if (!list.contains(cid)) {
            list.add(cid);
          }
        }
      }
    }
    if (renew != null) {
      renewByParticipant.put(pid, renew);
    }
    if (qStatus == null) {
      return response;
    }
    ObjectNode out = listFor(req, pid, qStatus, renew != null ? renew : renewByParticipant.get(pid));
    return out == null ? response : json(response, out, 200);
  }

  private JsonNode itemFor(String cid) {
    ObjectNode item = credentialItems.get(cid);
    if (item == null) {
      return null;
    }
    ObjectNode copy = item.deepCopy();
    String st = credentialStatus.get(cid);
    if (st != null) {
      copy.put("status", st);
    }
    return copy;
  }

  private ObjectNode listFor(Request req, String pid, String qStatus, JsonNode renew) {
    List<String> registered = credentialsByParticipant.get(pid);
    if (registered == null || registered.isEmpty()) {
      return null;
    }
    List<String> match = new ArrayList<>();
    for (String cid : registered) {
      if (qStatus.equals(credentialStatus.get(cid))) {
        match.add(cid);
      }
    }
    int page = Math.max(0, intParam(req, "page", 0));
    int pageSize = intParam(req, "pageSize", 10);
    if (pageSize < 1) {
      pageSize = 10;
    }
    ArrayNode arr = M.createArrayNode();
    long from = (long) page * pageSize;
    for (int i = (int) Math.min(from, match.size()); i < match.size() && i < from + pageSize; i++) {
      ObjectNode copy = credentialItems.get(match.get(i)).deepCopy();
      copy.put("status", credentialStatus.get(match.get(i)));
      arr.add(copy);
    }
    ObjectNode out = M.createObjectNode();
    out.set("items", arr);
    out.put("page", page);
    out.put("pageSize", pageSize);
    out.put("total", match.size());
    out.set("renew", renew != null && renew.isObject() ? renew : M.createObjectNode());
    return out;
  }

  private static int intParam(Request req, String name, int dflt) {
    try {
      if (req.queryParameter(name).isPresent()) {
        return Integer.parseInt(req.queryParameter(name).firstValue().trim());
      }
    } catch (NumberFormatException ignored) {
      // fall through
    }
    return dflt;
  }

  private static JsonNode readOrNull(String body) {
    try {
      return body == null || body.isBlank() ? null : M.readTree(body);
    } catch (Exception e) {
      return null;
    }
  }

  private static JsonNode ok200Json(Response response) {
    return response.getStatus() == 200 ? readOrNull(response.getBodyAsString()) : null;
  }

  private static Response json(Response base, JsonNode node) throws Exception {
    return json(base, node, base.getStatus());
  }

  private static Response json(Response base, JsonNode node, int status) throws Exception {
    return Response.Builder.like(base).but()
        .status(status)
        .headers(new HttpHeaders(httpHeader("Content-Type", "application/json")))
        .body(M.writeValueAsString(node))
        .build();
  }
}
