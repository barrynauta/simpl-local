package eu.simpl.offboarding.web;

import eu.simpl.offboarding.support.Json;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import tools.jackson.databind.node.ObjectNode;

/** Writes problem bodies with exactly type, title, status, detail and instance. */
public final class Problems {
  public static final String MEDIA_TYPE = "application/problem+json";

  private Problems() {}

  public static String body(ProblemType type, String detail) {
    ObjectNode n = Json.object();
    n.put("type", type.uri());
    n.put("title", type.title);
    n.put("status", type.status);
    String d = detail == null ? type.title : detail;
    n.put("detail", d.length() > 1000 ? d.substring(0, 1000) : d);
    n.put("instance", "urn:uuid:" + UUID.randomUUID());
    return Json.write(n);
  }

  public static void write(HttpServletResponse response, ApiException e) throws IOException {
    response.resetBuffer();
    response.setStatus(e.type.status);
    response.setContentType(MEDIA_TYPE);
    response.setCharacterEncoding("UTF-8");
    if (e.allow != null) {
      response.setHeader("Allow", e.allow);
    }
    byte[] b = body(e.type, e.detail).getBytes(StandardCharsets.UTF_8);
    response.setContentLength(b.length);
    response.getOutputStream().write(b);
    response.flushBuffer();
  }
}
