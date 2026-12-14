package eu.europa.ec.simpl.onboarding.notification;

import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

/**
 * Plain-text e-mails (D20 as amended O52: plain text as upstream; subject patterns and the SIMPL-19833 body proposal).
 */
public final class MailComposer {

    public record Mail(String subject, String body) {}

    private static final DateTimeFormatter DATE =
            DateTimeFormatter.ofPattern("dd/MM/yyyy").withZone(ZoneOffset.UTC);

    private MailComposer() {}

    public static Mail applicantStatus(MailEvent e, String statusLabel, String link) {
        StringBuilder body = new StringBuilder();
        body.append("Dear ").append(name(e)).append(",\n\n");
        body.append("Your onboarding request for ")
                .append(e.organization())
                .append(", created on ")
                .append(DATE.format(e.creationTimestamp()))
                .append(" has been updated to ")
                .append(statusLabel)
                .append(".\n\n");
        if (e.rejectionCause() != null && !e.rejectionCause().isBlank()) {
            body.append("Rejection cause: ").append(e.rejectionCause()).append("\n\n");
        }
        body.append("To review the request, open the following link: ")
                .append(link)
                .append("\n\n");
        body.append("Thank you\n");
        return new Mail(e.organization() + " - Onboarding Request " + statusLabel, body.toString());
    }

    public static Mail applicantExpired(MailEvent e, String statusLabel, String link) {
        StringBuilder body = new StringBuilder();
        body.append("Dear ").append(name(e)).append(",\n\n");
        body.append("Your onboarding request for ")
                .append(e.organization())
                .append(", created on ")
                .append(DATE.format(e.creationTimestamp()))
                .append(" has been deleted due to inactivity.\n\n");
        body.append("New status: ").append(statusLabel).append("\n");
        if (e.rejectionCause() != null) {
            body.append("Rejection cause: ").append(e.rejectionCause()).append("\n");
        }
        body.append("\nTo start a new onboarding application, open the following link: ")
                .append(link)
                .append("\n\n");
        body.append("Thank you\n");
        return new Mail(e.organization() + " - Onboarding Request Deleted", body.toString());
    }

    public static Mail notaryReview(MailEvent e, String statusLabel, String link) {
        String body = "Dear Notary,\n\n" + "The onboarding request for " + e.organization() + ", created on "
                + DATE.format(e.creationTimestamp()) + ", is now " + statusLabel + " and ready for review.\n\n"
                + "To review the request, open the following link: " + link + "\n\nThank you\n";
        return new Mail(e.organization() + " - Onboarding Request Ready for Review", body);
    }

    public static Mail notaryAutoApproved(MailEvent e, String statusLabel, String link) {
        String body = "Dear Notary,\n\n" + "The onboarding request for " + e.organization() + ", created on "
                + DATE.format(e.creationTimestamp()) + ", has been automatically approved. Its status is now "
                + statusLabel + ".\n\n" + "To view the request, open the following link: " + link
                + "\n\nThank you\n";
        return new Mail(e.organization() + " - Onboarding Request Automatically Approved", body);
    }

    private static String name(MailEvent e) {
        return e.applicantFirstName() == null || e.applicantFirstName().isBlank()
                ? "Applicant"
                : e.applicantFirstName();
    }
}
