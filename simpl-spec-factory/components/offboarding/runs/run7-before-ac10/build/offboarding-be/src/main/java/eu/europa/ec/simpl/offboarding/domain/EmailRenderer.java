package eu.europa.ec.simpl.offboarding.domain;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Renders the e-mail of OB-R12 from the texts offb.email.* (U11, U16): every placeholder cleaned of control
 * characters and cut to 255 characters (m25, D138, D151); paragraphs separated by one blank line (C30).
 */
public final class EmailRenderer {
    static final String SUBJECT = "{organization} has been offboarded from the data space {dataSpaceName}";
    static final List<String> BODY = List.of(
            "Dear representative of {organization},",
            "On {offboardedAt}, the governance authority {governanceAuthorityName} offboarded {organization}"
                    + " (participant id {participantId}) from the data space {dataSpaceName}.",
            "No credential of {organization} is valid any longer. It can no longer obtain credentials or publish"
                    + " resource descriptions, and other agents of the data space stop accepting its earlier credentials"
                    + " within a short time. Any accounts it had on the governance authority agent have been disabled.",
            "Off-boarding is final and cannot be undone. To take part in the data space again, {organization} must be"
                    + " onboarded again as a new participant.",
            "If you have questions, contact the governance authority at {governanceAuthorityContact}.",
            "Reference: {offboardingId}. This message was sent automatically; please do not reply to it.");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH);

    private final String dataSpaceName;
    private final String authorityName;
    private final String authorityContact;
    private final ZoneId zone;

    public EmailRenderer(String dataSpaceName, String authorityName, String authorityContact, ZoneId zone) {
        this.dataSpaceName = dataSpaceName;
        this.authorityName = authorityName;
        this.authorityContact = authorityContact;
        this.zone = zone;
    }

    /** A rendered e-mail. */
    public record Email(String subject, String body) {}

    public Email render(String organization, String participantId, String offboardingId, Instant finishedAt) {
        Map<String, String> values = Map.of(
                "organization", clean(organization),
                "dataSpaceName", clean(dataSpaceName),
                "offboardedAt", DATE.format(finishedAt.atZone(zone)),
                "governanceAuthorityName", clean(authorityName),
                "governanceAuthorityContact", clean(authorityContact),
                "participantId", clean(participantId),
                "offboardingId", clean(offboardingId));
        String subject = fill(SUBJECT, values);
        String body =
                String.join("\n\n", BODY.stream().map(p -> fill(p, values)).toList());
        return new Email(subject, body);
    }

    /** Removes control characters (CR, LF and the rest) and cuts the value to 255 characters. */
    public static String clean(String value) {
        if (value == null) {
            return "";
        }
        String cleaned = value.replaceAll("\\p{Cntrl}+", " ").strip();
        if (cleaned.codePointCount(0, cleaned.length()) > 255) {
            cleaned = cleaned.substring(0, cleaned.offsetByCodePoints(0, 255));
        }
        return cleaned;
    }

    private static String fill(String template, Map<String, String> values) {
        String result = template;
        for (Map.Entry<String, String> entry : values.entrySet()) {
            result = result.replace("{" + entry.getKey() + "}", entry.getValue());
        }
        return result;
    }
}
