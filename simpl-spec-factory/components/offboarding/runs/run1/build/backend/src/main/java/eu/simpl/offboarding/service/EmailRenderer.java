package eu.simpl.offboarding.service;

import eu.simpl.offboarding.config.OffboardingProperties;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * Renders the e-mail notice from the step 5 texts offb.email.* (AD-13, U6, U11, U16); placeholders cleaned of
 * control characters and cut to 255 characters (m25).
 */
@Component
public class EmailRenderer {
    static final String SUBJECT = "{organization} has been offboarded from the data space {dataSpaceName}";
    static final String[] BODY = {
        "Dear representative of {organization},",
        "On {offboardedAt}, the governance authority {governanceAuthorityName} offboarded {organization} "
            + "(participant id {participantId}) from the data space {dataSpaceName}.",
        "No credential of {organization} is valid any longer. It can no longer obtain credentials or publish "
            + "resource descriptions, and other agents of the data space stop accepting its earlier credentials "
            + "within a short time. Any accounts it had on the governance authority agent have been disabled.",
        "Off-boarding is final and cannot be undone. To take part in the data space again, {organization} must be "
            + "onboarded again as a new participant.",
        "If you have questions, contact the governance authority at {governanceAuthorityContact}.",
        "Reference: {offboardingId}. This message was sent automatically; please do not reply to it."
    };
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH);

    private final OffboardingProperties p;

    public EmailRenderer(OffboardingProperties p) {
        this.p = p;
    }

    public record Email(String subject, String message) {
    }

    public Email render(String organization, UUID participantId, UUID offboardingId, Instant finishedAt) {
        Map<String, String> v = Map.of(
                "organization", clean(organization),
                "dataSpaceName", clean(p.dataSpaceName()),
                "governanceAuthorityName", clean(p.authorityName()),
                "governanceAuthorityContact", clean(p.authorityContact()),
                "participantId", participantId.toString(),
                "offboardingId", offboardingId.toString(),
                "offboardedAt", DATE.format(finishedAt.atZone(p.timeZone())));
        String subject = fill(SUBJECT, v);
        StringBuilder body = new StringBuilder();
        for (String para : BODY) {
            if (!body.isEmpty()) {
                body.append("\n\n");
            }
            body.append(fill(para, v));
        }
        return new Email(subject, body.toString());
    }

    static String clean(String s) {
        if (s == null) {
            return "";
        }
        String c = s.replaceAll("\\p{Cntrl}", "").replace(" ", "").replace(" ", "");
        return c.codePointCount(0, c.length()) > 255 ? c.substring(0, c.offsetByCodePoints(0, 255)) : c;
    }

    private static String fill(String template, Map<String, String> v) {
        return java.util.regex.Pattern.compile("\\{(\\w+)}").matcher(template)
                .replaceAll(m -> java.util.regex.Matcher.quoteReplacement(v.getOrDefault(m.group(1), m.group())));
    }
}
