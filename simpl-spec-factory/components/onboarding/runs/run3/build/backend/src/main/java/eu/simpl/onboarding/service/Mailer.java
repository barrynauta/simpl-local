package eu.simpl.onboarding.service;

import eu.simpl.onboarding.config.OnboardingProperties;
import eu.simpl.onboarding.domain.RequestStatus;
import eu.simpl.onboarding.store.OutboxStore;
import eu.simpl.onboarding.store.RequestStore.RequestRow;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import org.springframework.stereotype.Component;
import org.springframework.web.util.HtmlUtils;

/**
 * Writes the e-mails of D20 to the outbox (D71), in the transaction of the status change. NOTARY mails are addressed
 * to the role and expanded to every NOTARY user when sent. Every inserted value is HTML-escaped.
 */
@Component
public class Mailer {

    public static final String ROLE_PREFIX = "ROLE:";
    public static final String FIRST_NAME = "{{firstName}}";
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm 'UTC'");

    private final OutboxStore outbox;
    private final String uiBase;

    public Mailer(OutboxStore outbox, OnboardingProperties props) {
        this.outbox = outbox;
        String base = props.uiBaseUrl() == null ? "" : props.uiBaseUrl();
        this.uiBase = base.endsWith("/") ? base.substring(0, base.length() - 1) : base;
    }

    /** A move to IN_REVIEW: one mail to each NOTARY user (SIMPL-19832/AC1). */
    public void readyForReview(RequestRow r) {
        String org = esc(r.organization());
        String body = "<p>Dear " + FIRST_NAME + ",</p>"
                + "<p>The onboarding request for <b>" + org + "</b>, created on " + created(r)
                + ", is ready for review. Its status is now <b>" + RequestStatus.IN_REVIEW.label() + "</b>.</p>"
                + "<p>To review the request, open the following link: " + link(notaryLink(r)) + "</p>"
                + "<p>Thank you</p>";
        outbox.add(ROLE_PREFIX + "NOTARY", null, r.organization() + " - Onboarding Request Ready for Review", body);
    }

    /** An automatic approval: one mail to each NOTARY user (SIMPL-19832/AC2). */
    public void automaticallyApproved(RequestRow r) {
        String org = esc(r.organization());
        String body = "<p>Dear " + FIRST_NAME + ",</p>"
                + "<p>The onboarding request for <b>" + org + "</b>, created on " + created(r)
                + ", has been automatically approved. Its status is now <b>" + RequestStatus.APPROVED.label()
                + "</b>.</p><p>To review the request, open the following link: " + link(notaryLink(r)) + "</p>"
                + "<p>Thank you</p>";
        outbox.add(
                ROLE_PREFIX + "NOTARY", null, r.organization() + " - Onboarding Request Automatically Approved", body);
    }

    /** A status change the applicant is told about (SIMPL-19833, D20): approved, rejected, back in progress. */
    public void applicantStatus(RequestRow r, RequestStatus status, String rejectionCause) {
        if (r.ownerEmail() == null || r.ownerEmail().isBlank()) {
            return;
        }
        StringBuilder body = new StringBuilder()
                .append("<p>Dear ")
                .append(esc(r.ownerFirstName() == null ? "" : r.ownerFirstName()))
                .append(",</p>")
                .append("<p>Your onboarding request for <b>")
                .append(esc(r.organization()))
                .append("</b>, created on ")
                .append(created(r))
                .append(", has been updated to <b>")
                .append(status.label())
                .append("</b>.</p>");
        if (rejectionCause != null) {
            body.append("<p>Rejection cause: ").append(esc(rejectionCause)).append("</p>");
        }
        body.append("<p>To review the request, open the following link: ")
                .append(link(applicantLink(r)))
                .append("</p><p>Thank you</p>");
        outbox.add(
                r.ownerEmail(),
                r.ownerFirstName(),
                r.organization() + " - Onboarding Request " + status.label(),
                body.toString());
    }

    private String notaryLink(RequestRow r) {
        return uiBase + "/onboarding/administration/" + r.id();
    }

    private String applicantLink(RequestRow r) {
        return uiBase + "/onboarding/application/onboarding-requests/" + r.id();
    }

    private static String link(String url) {
        return "<a href=\"" + esc(url) + "\">" + esc(url) + "</a>";
    }

    private static String created(RequestRow r) {
        return DATE.format(r.createdAt().atOffset(ZoneOffset.UTC));
    }

    public static String esc(String value) {
        return value == null ? "" : HtmlUtils.htmlEscape(value);
    }
}
