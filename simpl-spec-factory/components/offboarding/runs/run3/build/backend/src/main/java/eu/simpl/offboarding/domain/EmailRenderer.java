package eu.simpl.offboarding.domain;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Renders the e-mail notice from the offb.email.* texts (U6, U11, U16, m25). */
public final class EmailRenderer {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH);
    private static final List<String> BODY = List.of("greeting", "what", "effects", "final", "contact", "reference");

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

    public record Email(String subject, String message) {
    }

    public Email render(String organization, String participantId, String offboardingId, Instant finishedAt) {
        Map<String, String> values = Map.of(
                "organization", TextRules.clean(organization),
                "participantId", TextRules.clean(participantId),
                "offboardingId", TextRules.clean(offboardingId),
                "dataSpaceName", TextRules.clean(dataSpaceName),
                "governanceAuthorityName", TextRules.clean(authorityName),
                "governanceAuthorityContact", TextRules.clean(authorityContact),
                "offboardedAt", DATE.format(finishedAt.atZone(zone)));
        String subject = fill(texts.get("offb.email.subject"), values);
        StringBuilder body = new StringBuilder();
        for (String part : BODY) {
            if (!body.isEmpty()) {
                body.append("\n\n");
            }
            body.append(fill(texts.get("offb.email.body." + part), values));
        }
        return new Email(subject, body.toString());
    }

    static String fill(String template, Map<String, String> values) {
        String out = template == null ? "" : template;
        for (Map.Entry<String, String> e : values.entrySet()) {
            out = out.replace("{" + e.getKey() + "}", e.getValue());
        }
        return out;
    }
}
