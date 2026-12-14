package eu.europa.ec.simpl.offboarding.domain;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/** Renders the e-mail notice from the step 5 texts offb.email.* (U6, U11, U16, OFFB-12). */
public final class EmailRenderer {

    static final String SUBJECT = "{organization} has been offboarded from the data space {dataSpaceName}";
    static final List<String> BODY = List.of(
            "Dear representative of {organization},",
            "On {offboardedAt}, the governance authority {governanceAuthorityName} offboarded {organization}"
                    + " (participant id {participantId}) from the data space {dataSpaceName}.",
            "No credential of {organization} is valid any longer. It can no longer obtain credentials or publish"
                    + " resource descriptions, and other agents of the data space stop accepting its earlier"
                    + " credentials within a short time. Any accounts it had on the governance authority agent have"
                    + " been disabled.",
            "Off-boarding is final and cannot be undone. To take part in the data space again, {organization} must"
                    + " be onboarded again as a new participant.",
            "If you have questions, contact the governance authority at {governanceAuthorityContact}.",
            "Reference: {offboardingId}. This message was sent automatically; please do not reply to it.");

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH);

    private final String dataSpaceName;
    private final String authorityName;
    private final String authorityContact;
    private final ZoneId zone;

    public EmailRenderer(String dataSpaceName, String authorityName, String authorityContact, ZoneId zone) {
        this.dataSpaceName = TextSanitizer.placeholder(dataSpaceName);
        this.authorityName = TextSanitizer.placeholder(authorityName);
        this.authorityContact = TextSanitizer.placeholder(authorityContact);
        this.zone = zone;
    }

    /**
     * A rendered notice.
     *
     * @param subject the subject line
     * @param message the plain-text body, paragraphs separated by one blank line
     */
    public record Rendered(String subject, String message) {}

    public Rendered render(String organization, UUID participantId, UUID offboardingId, Instant offboardedAt) {
        String org = TextSanitizer.placeholder(organization);
        String date = DATE.format(offboardedAt.atZone(zone));
        String subject = fill(SUBJECT, org, participantId, offboardingId, date);
        StringBuilder body = new StringBuilder();
        for (String paragraph : BODY) {
            if (!body.isEmpty()) {
                body.append("\n\n");
            }
            body.append(fill(paragraph, org, participantId, offboardingId, date));
        }
        return new Rendered(subject, body.toString());
    }

    private String fill(String text, String org, UUID participantId, UUID offboardingId, String date) {
        return text.replace("{organization}", org)
                .replace("{dataSpaceName}", dataSpaceName)
                .replace("{governanceAuthorityName}", authorityName)
                .replace("{governanceAuthorityContact}", authorityContact)
                .replace("{participantId}", String.valueOf(participantId))
                .replace("{offboardingId}", String.valueOf(offboardingId))
                .replace("{offboardedAt}", date);
    }
}
