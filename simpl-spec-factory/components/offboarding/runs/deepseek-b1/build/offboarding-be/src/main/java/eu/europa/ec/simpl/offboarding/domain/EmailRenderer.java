package eu.europa.ec.simpl.offboarding.domain;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import org.springframework.stereotype.Component;

/**
 * Renders the off-boarding e-mail subject and plain-text body (OB-R12, U11, U16) from the step 5
 * texts. Every placeholder is cleaned: control characters are removed and the value is cut to 255
 * characters (m25).
 */
@Component
public class EmailRenderer {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH);

    public String subject(String organization, String dataSpaceName) {
        return clean(organization) + " has been offboarded from the data space " + clean(dataSpaceName);
    }

    public String body(
            String organization,
            String participantId,
            String offboardingId,
            Instant offboardedAt,
            ZoneId zone,
            String dataSpaceName,
            String authorityName,
            String authorityContact) {
        String org = clean(organization);
        String when = offboardedAt.atZone(zone).format(DATE);
        StringBuilder sb = new StringBuilder();
        sb.append("Dear representative of ").append(org).append(",");
        sb.append("\n\n");
        sb.append("On ")
                .append(when)
                .append(", the governance authority ")
                .append(clean(authorityName))
                .append(" offboarded ")
                .append(org)
                .append(" (participant id ")
                .append(clean(participantId))
                .append(") from the data space ")
                .append(clean(dataSpaceName))
                .append(".");
        sb.append("\n\n");
        sb.append("No credential of ")
                .append(org)
                .append(" is valid any longer. It can no longer obtain credentials or publish resource")
                .append(" descriptions, and other agents of the data space stop accepting its earlier")
                .append(" credentials within a short time. Any accounts it had on the governance authority")
                .append(" agent have been disabled.");
        sb.append("\n\n");
        sb.append("Off-boarding is final and cannot be undone. To take part in the data space again, ")
                .append(org)
                .append(" must be onboarded again as a new participant.");
        sb.append("\n\n");
        sb.append("If you have questions, contact the governance authority at ")
                .append(clean(authorityContact))
                .append(".");
        sb.append("\n\n");
        sb.append("Reference: ")
                .append(clean(offboardingId))
                .append(". This message was sent automatically; please do not reply to it.");
        return sb.toString();
    }

    private static String clean(String value) {
        if (value == null) {
            return "";
        }
        String cleaned = value.replaceAll("[\\p{Cntrl}]", "");
        if (cleaned.length() > 255) {
            return cleaned.substring(0, 255);
        }
        return cleaned;
    }
}
