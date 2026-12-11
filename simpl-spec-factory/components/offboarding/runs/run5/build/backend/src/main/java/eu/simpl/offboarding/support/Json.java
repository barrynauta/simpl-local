package eu.simpl.offboarding.support;

import tools.jackson.core.StreamReadFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

/** One JSON mapper (Jackson 3) for the whole service. */
public final class Json {
  public static final ObjectMapper MAPPER = JsonMapper.builder()
      .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION).build();

  private Json() {}

  public static ObjectNode object() {
    return MAPPER.createObjectNode();
  }

  public static ArrayNode array() {
    return MAPPER.createArrayNode();
  }

  public static JsonNode parse(String s) {
    return MAPPER.readTree(s);
  }

  /** Parses or returns null when the text is not JSON. */
  public static JsonNode tryParse(String s) {
    try {
      return s == null ? null : MAPPER.readTree(s);
    } catch (RuntimeException e) {
      return null;
    }
  }

  public static String write(Object o) {
    return MAPPER.writeValueAsString(o);
  }

  public static String text(JsonNode n, String field) {
    JsonNode v = n == null ? null : n.get(field);
    return v != null && v.isString() ? v.asString() : null;
  }
}
