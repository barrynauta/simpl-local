package eu.simpl.offboarding.domain;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Renders the e-mail of OB-R12 from the step 5 texts offb.email.* (U6, U11, U16, m10, m25): English, plain text,
 * paragraphs separated by one blank line, the reference line last. Every placeholder is cleaned of control
 * characters and cut to 255 characters.
 */
public final class EmailRenderer {

    static final String SUBJECT = "{organization} has been offboarded from the data space {dataSpaceName}";
    static final List<String> BODY = List.of(
            "Dear representative of {organization},",
            "On {offboardedAt}, the governance authority {governanceAuthorityName} offboarded {organization} "
                    + "(participant id {participantId}) from the data space {dataSpaceName}.",
            "No credential of {organization} is valid any longer. It can no longer obtain credentials or publish "
                    + "resource descriptions, and other agents of the data space stop accepting its earlier "
                    + "credentials within a short time. Any accounts it had on the governance authority agent have "
                    + "been disabled.",
            "Off-boarding is final and cannot be undone. To take part in the data space again, {organization} must "
                    + "be onboarded again as a new participant.",
            "If you have questions, contact the governance authority at {governanceAuthorityContact}.",
            "Reference: {offboardingId}. This message was sent automatically; please do not reply to it.");

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH);
    static final int MAX_PLACEHOLDER = 255;

    private EmailRenderer() {
    }

    /** A rendered e-mail. */
    public record Email(String subject, String body) {
    }

    /** Configuration values of the e-mail (E107). */
    public record Settings(String dataSpaceName, String authorityName, String authorityContact, ZoneId zone) {
    }

    public static Email render(Settings settings, String organization, UUID participantId, UUID offboardingId,
                               Instant finishedAt) {
        Map<String, String> values = new LinkedHashMap<>();
        values.put("organization", clean(organization));
        values.put("dataSpaceName", clean(settings.dataSpaceName()));
        values.put("governanceAuthorityName", clean(settings.authorityName()));
        values.put("governanceAuthorityContact", clean(settings.authorityContact()));
        values.put("participantId", clean(String.valueOf(participantId)));
        values.put("offboardingId", clean(String.valueOf(offboardingId)));
        values.put("offboardedAt", DATE.format(finishedAt.atZone(settings.zone())));
        String subject = fill(SUBJECT, values);
        StringBuilder body = new StringBuilder();
        for (String paragraph : BODY) {
            if (!body.isEmpty()) {
                body.append("\n\n");
            }
            body.append(fill(paragraph, values));
        }
        return new Email(subject, body.toString());
    }

    /** Removes control characters (CR, LF and the rest) and cuts to 255 characters (m25, OWASP-04). */
    public static String clean(String value) {
        if (value == null) {
            return "";
        }
        StringBuilder out = new StringBuilder(value.length());
        value.codePoints().filter(cp -> !Character.isISOControl(cp) && cp != 0x2028 && cp != 0x2029)
                .forEach(out::appendCodePoint);
        String cleaned = out.toString();
        if (cleaned.codePointCount(0, cleaned.length()) > MAX_PLACEHOLDER) {
            cleaned = cleaned.substring(0, cleaned.offsetByCodePoints(0, MAX_PLACEHOLDER));
        }
        return cleaned;
    }

    static String fill(String template, Map<String, String> values) {
        String result = template;
        for (Map.Entry<String, String> e : values.entrySet()) {
            result = result.replace("{" + e.getKey() + "}", e.getValue());
        }
        return result;
    }
}
