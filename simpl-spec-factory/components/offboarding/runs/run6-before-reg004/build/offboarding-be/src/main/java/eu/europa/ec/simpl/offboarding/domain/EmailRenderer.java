package eu.europa.ec.simpl.offboarding.domain;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Map;

/** Renders the e-mail notice of OFFB-12 from the step 5 texts (offb.email.*), placeholders cleaned (OWASP-04, D138). */
public final class EmailRenderer {
    static final String SUBJECT = "{organization} has been offboarded from the data space {dataSpaceName}";
    static final String[] BODY = {
        "Dear representative of {organization},",
        "On {offboardedAt}, the governance authority {governanceAuthorityName} offboarded {organization} (participant id"
                + " {participantId}) from the data space {dataSpaceName}.",
        "No credential of {organization} is valid any longer. It can no longer obtain credentials or publish resource"
                + " descriptions, and other agents of the data space stop accepting its earlier credentials within a"
                + " short time. Any accounts it had on the governance authority agent have been disabled.",
        "Off-boarding is final and cannot be undone. To take part in the data space again, {organization} must be"
                + " onboarded again as a new participant.",
        "If you have questions, contact the governance authority at {governanceAuthorityContact}.",
        "Reference: {offboardingId}. This message was sent automatically; please do not reply to it."
    };
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH);

    private EmailRenderer() {}

    public record Rendered(String subject, String message) {}

    public static Rendered render(
            String organization,
            String participantId,
            String offboardingId,
            Instant offboardedAt,
            ZoneId zone,
            String dataSpaceName,
            String authorityName,
            String authorityContact) {
        Map<String, String> values = Map.of(
                "organization", clean(organization),
                "participantId", clean(participantId),
                "offboardingId", clean(offboardingId),
                "offboardedAt", DATE.format(offboardedAt.atZone(zone)),
                "dataSpaceName", clean(dataSpaceName),
                "governanceAuthorityName", clean(authorityName),
                "governanceAuthorityContact", clean(authorityContact));
        StringBuilder body = new StringBuilder();
        for (int i = 0; i < BODY.length; i++) {
            if (i > 0) {
                body.append("\n\n");
            }
            body.append(fill(BODY[i], values));
        }
        return new Rendered(fill(SUBJECT, values), body.toString());
    }

    /** Removes control characters (CR, LF and the rest) and cuts to 255 characters. */
    public static String clean(String value) {
        if (value == null) {
            return "";
        }
        String noControl = value.replaceAll("\\p{Cntrl}", " ").replaceAll("[\\u2028\\u2029\\u0085]", " ");
        return noControl.length() > 255 ? noControl.substring(0, 255) : noControl;
    }

    private static String fill(String template, Map<String, String> values) {
        String out = template;
        for (Map.Entry<String, String> e : values.entrySet()) {
            out = out.replace("{" + e.getKey() + "}", e.getValue());
        }
        return out;
    }
}
