package eu.simpl.offboarding.domain;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Renders the e-mail notice from the step 5 texts offb.email.* (U6, U11, U16, m25, D138, D151). */
public final class EmailRenderer {
  public static final int PLACEHOLDER_MAX = 255;
  private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMMM uuuu", Locale.ENGLISH);
  private static final List<String> BODY_KEYS = List.of("greeting", "what", "effects", "final", "contact", "reference");

  private final Map<String, String> texts;
  private final String dataSpaceName;
  private final String authorityName;
  private final String authorityContact;
  private final ZoneId zone;

  public EmailRenderer(Map<String, String> texts, String dataSpaceName, String authorityName,
      String authorityContact, ZoneId zone) {
    this.texts = texts;
    this.dataSpaceName = dataSpaceName;
    this.authorityName = authorityName;
    this.authorityContact = authorityContact;
    this.zone = zone;
  }

  public record Email(String subject, String message) {}

  public Email render(String organization, String participantId, String offboardingId, Instant offboardedAt) {
    Map<String, String> values = new LinkedHashMap<>();
    values.put("organization", clean(organization));
    values.put("participantId", clean(participantId));
    values.put("offboardingId", clean(offboardingId));
    values.put("dataSpaceName", clean(dataSpaceName));
    values.put("governanceAuthorityName", clean(authorityName));
    values.put("governanceAuthorityContact", clean(authorityContact));
    values.put("offboardedAt", DATE.format(offboardedAt.atZone(zone)));
    String subject = fill(text("offb.email.subject"), values);
    StringBuilder body = new StringBuilder();
    for (String key : BODY_KEYS) {
      if (!body.isEmpty()) {
        body.append("\n\n");
      }
      body.append(fill(text("offb.email.body." + key), values));
    }
    return new Email(subject, body.toString());
  }

  private String text(String key) {
    String t = texts.get(key);
    if (t == null) {
      throw new IllegalStateException("Missing text " + key);
    }
    return t;
  }

  static String fill(String template, Map<String, String> values) {
    String out = template;
    for (Map.Entry<String, String> e : values.entrySet()) {
      out = out.replace("{" + e.getKey() + "}", e.getValue());
    }
    return out;
  }

  /** Removes control characters (CR, LF and the rest) and cuts to 255 characters. */
  public static String clean(String value) {
    if (value == null) {
      return "";
    }
    StringBuilder sb = new StringBuilder();
    value.codePoints().filter(cp -> !Character.isISOControl(cp) && cp != 0x2028 && cp != 0x2029)
        .forEach(sb::appendCodePoint);
    String s = sb.toString();
    if (s.codePointCount(0, s.length()) > PLACEHOLDER_MAX) {
      s = s.substring(0, s.offsetByCodePoints(0, PLACEHOLDER_MAX));
    }
    return s;
  }
}
