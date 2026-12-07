package eu.simpl.offboarding.domain;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Renders the e-mail notice (OFFB-12, U6, U11, U16, m25): subject and plain-text body from the offb.email.*
 * texts, paragraphs joined by one blank line, the date written out in English in the time zone of the
 * governance authority agent. Every placeholder value is cleaned: control characters removed, cut to 255.
 */
public final class EmailRenderer {

    static final List<String> BODY_KEYS = List.of("offb.email.body.greeting", "offb.email.body.what",
            "offb.email.body.effects", "offb.email.body.final", "offb.email.body.contact", "offb.email.body.reference");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH);
    private static final int MAX_VALUE = 255;

    private final Map<String, String> texts;
    private final String dataSpaceName;
    private final String authorityName;
    private final String authorityContact;
    private final ZoneId zone;

    public EmailRenderer(Map<String, String> texts, String dataSpaceName, String authorityName, String authorityContact, ZoneId zone) {
        this.texts = Map.copyOf(texts);
        this.dataSpaceName = dataSpaceName;
        this.authorityName = authorityName;
        this.authorityContact = authorityContact;
        this.zone = zone;
    }

    /** Subject and body of one notice. */
    public record Email(String subject, String body) {
    }

    public Email render(String organization, UUID participantId, UUID offboardingId, Instant offboardedAt) {
        Map<String, String> values = Map.of(
                "organization", clean(organization),
                "participantId", clean(String.valueOf(participantId)),
                "offboardingId", clean(String.valueOf(offboardingId)),
                "offboardedAt", DATE.format(offboardedAt.atZone(zone)),
                "dataSpaceName", clean(dataSpaceName),
                "governanceAuthorityName", clean(authorityName),
                "governanceAuthorityContact", clean(authorityContact));
        String subject = fill(texts.get("offb.email.subject"), values);
        StringBuilder body = new StringBuilder();
        for (String key : BODY_KEYS) {
            if (!body.isEmpty()) {
                body.append("\n\n");
            }
            body.append(fill(texts.get(key), values));
        }
        return new Email(subject, body.toString());
    }

    /** Removes control characters (CR, LF and the rest) and cuts the value to 255 characters (OWASP-04). */
    public static String clean(String value) {
        if (value == null) {
            return "";
        }
        String cleaned = value.replaceAll("[\\p{Cntrl}\\u2028\\u2029\\u0085]", "");
        if (cleaned.codePointCount(0, cleaned.length()) > MAX_VALUE) {
            cleaned = cleaned.substring(0, cleaned.offsetByCodePoints(0, MAX_VALUE));
        }
        return cleaned;
    }

    static String fill(String template, Map<String, String> values) {
        if (template == null) {
            throw new IllegalStateException("E-mail text missing");
        }
        return java.util.regex.Pattern.compile("\\{(\\w+)}").matcher(template)
                .replaceAll(m -> java.util.regex.Matcher.quoteReplacement(values.getOrDefault(m.group(1), m.group(0))));
    }
}
