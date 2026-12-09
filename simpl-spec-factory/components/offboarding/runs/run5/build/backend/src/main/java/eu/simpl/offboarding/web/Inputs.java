package eu.simpl.offboarding.web;

import eu.simpl.offboarding.domain.ReasonRule;
import eu.simpl.offboarding.support.Json;
import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.http.MediaType;
import tools.jackson.databind.JsonNode;

/** Validation of path, query, headers and body (D120, D143, V1); every failure is a 400 or 415/406. */
public final class Inputs {
  private static final Pattern UUID_RE = Pattern.compile(
      "^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$");
  private static final MediaType PROBLEM = MediaType.parseMediaType("application/problem+json");

  private Inputs() {}

  public static UUID uuid(String raw, String name) {
    String v = decode(raw, false);
    if (v == null || !UUID_RE.matcher(v).matches()) {
      throw new ApiException(ProblemType.INVALID_INPUT, "Path parameter '" + name + "' must be a UUID");
    }
    return UUID.fromString(v);
  }

  /** Parses the raw query string; an unparsable one is 400 (D143). */
  public static Map<String, List<String>> query(String raw) {
    Map<String, List<String>> out = new LinkedHashMap<>();
    if (raw == null || raw.isEmpty()) {
      return out;
    }
    for (String part : raw.split("&", -1)) {
      if (part.isEmpty()) {
        continue;
      }
      int eq = part.indexOf('=');
      String name = decode(eq < 0 ? part : part.substring(0, eq), true);
      String value = eq < 0 ? "" : decode(part.substring(eq + 1), true);
      if (name == null || value == null || name.isEmpty()) {
        throw new ApiException(ProblemType.INVALID_INPUT, "The query string cannot be parsed");
      }
      out.computeIfAbsent(name, k -> new ArrayList<>()).add(value);
    }
    return out;
  }

  /** Strict percent decoding with UTF-8 validation; null when malformed. */
  static String decode(String s, boolean plusIsSpace) {
    ByteArrayOutputStream bytes = new ByteArrayOutputStream();
    for (int i = 0; i < s.length(); i++) {
      char c = s.charAt(i);
      if (c == '%') {
        if (i + 2 >= s.length()) {
          return null;
        }
        int hi = Character.digit(s.charAt(i + 1), 16);
        int lo = Character.digit(s.charAt(i + 2), 16);
        if (hi < 0 || lo < 0) {
          return null;
        }
        bytes.write(hi * 16 + lo);
        i += 2;
      } else if (c == '+' && plusIsSpace) {
        bytes.write(' ');
      } else if (c < 0x80) {
        bytes.write(c);
      } else {
        byte[] b = String.valueOf(c).getBytes(StandardCharsets.UTF_8);
        bytes.write(b, 0, b.length);
      }
    }
    try {
      return StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
          .onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(bytes.toByteArray())).toString();
    } catch (CharacterCodingException e) {
      return null;
    }
  }

  public static boolean isJson(String contentType) {
    if (contentType == null) {
      return false;
    }
    try {
      MediaType mt = MediaType.parseMediaType(contentType);
      return "application".equalsIgnoreCase(mt.getType()) && "json".equalsIgnoreCase(mt.getSubtype());
    } catch (IllegalArgumentException e) {
      return false;
    }
  }

  /** True when the Accept header allows application/json or application/problem+json (D5 step 5). */
  public static boolean acceptable(String accept) {
    if (accept == null || accept.isBlank()) {
      return true;
    }
    try {
      for (MediaType mt : MediaType.parseMediaTypes(accept)) {
        if (mt.getQualityValue() > 0 && (mt.includes(MediaType.APPLICATION_JSON) || mt.includes(PROBLEM))) {
          return true;
        }
      }
      return false;
    } catch (IllegalArgumentException e) {
      return false;
    }
  }

  /** The body {reason} of offboardParticipant and createForcedOffboardingRequest (additionalProperties false). */
  public static String reason(byte[] body) {
    if (body == null || body.length == 0) {
      throw new ApiException(ProblemType.INVALID_INPUT, "The request body with member 'reason' is missing");
    }
    JsonNode n;
    try {
      String text = StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
          .decode(ByteBuffer.wrap(body)).toString();
      n = Json.parse(text);
    } catch (CharacterCodingException | RuntimeException e) {
      throw new ApiException(ProblemType.INVALID_INPUT, "The request body is not valid JSON");
    }
    if (n == null || !n.isObject()) {
      throw new ApiException(ProblemType.INVALID_INPUT, "The request body must be a JSON object");
    }
    for (String name : n.propertyNames()) {
      if (!"reason".equals(name)) {
        throw new ApiException(ProblemType.INVALID_INPUT, "Member '" + EmailSafe.cut(name) + "' is not allowed");
      }
    }
    JsonNode r = n.get("reason");
    if (r != null && !r.isString()) {
      throw new ApiException(ProblemType.INVALID_INPUT, "Member 'reason' must be a string");
    }
    String reason = r == null ? null : r.asString();
    String violation = ReasonRule.violation(reason);
    if (violation != null) {
      throw new ApiException(ProblemType.INVALID_INPUT, violation);
    }
    return reason;
  }

  /** Cuts echoed client text in problem details. */
  static final class EmailSafe {
    private EmailSafe() {}

    static String cut(String s) {
      String c = s.replaceAll("\\p{Cntrl}", "");
      return c.length() > 64 ? c.substring(0, 64) : c;
    }
  }
}
