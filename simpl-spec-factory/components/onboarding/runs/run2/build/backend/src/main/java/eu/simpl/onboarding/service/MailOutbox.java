package eu.simpl.onboarding.service;

import eu.simpl.onboarding.config.OnboardingProperties;
import eu.simpl.onboarding.domain.Enums.RequestStatus;
import eu.simpl.onboarding.persistence.OutboxEntity;
import eu.simpl.onboarding.persistence.Repositories;
import eu.simpl.onboarding.persistence.RequestEntity;
import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.web.util.HtmlUtils;

/**
 * Writes e-mails to the outbox in the caller's transaction (D20, D71). The job sends them. A NOTARY e-mail has
 * recipient role NOTARY and no address: the job expands it to every Keycloak user with the NOTARY role.
 */
@Component
public class MailOutbox {

    public static final String ROLE_NOTARY = "NOTARY";
    public static final String ROLE_APPLICANT = "APPLICANT";

    /** Why the applicant gets an e-mail. */
    public enum ApplicantEvent {
        APPROVED("Approved"), REJECTED("Rejected"), REVISION_REQUESTED("Revision Requested"),
        RETURNED_FOR_CORRECTION("Returned for Correction");

        private final String subject;

        ApplicantEvent(String subject) {
            this.subject = subject;
        }
    }

    private final Repositories.Outbox outbox;
    private final OnboardingProperties props;

    public MailOutbox(Repositories.Outbox outbox, OnboardingProperties props) {
        this.outbox = outbox;
        this.props = props;
    }

    /** D20: on every move to IN_REVIEW, one e-mail to each NOTARY. */
    public void readyForReview(RequestEntity r) {
        String org = r.getOrganization();
        String body = page("<p>The onboarding request of <b>" + esc(org) + "</b> is ready for review.</p>"
                + "<p>Status: " + esc(RequestStatus.IN_REVIEW.label()) + "</p>" + link(r.getId()));
        add(null, ROLE_NOTARY, org + " - Onboarding Request Ready for Review", body);
    }

    /** D20: to the applicant (snapshot e-mail) on APPROVED, REJECTED, revision requested, returned for correction. */
    public void toApplicant(RequestEntity r, ApplicantEvent event) {
        if (r.getApplicantEmail() == null || r.getApplicantEmail().isBlank()) {
            return;
        }
        RequestStatus status = RequestStatus.valueOf(r.getStatus());
        StringBuilder html = new StringBuilder();
        html.append("<p>Dear ").append(esc(fullName(r))).append(",</p>")
                .append("<p>The onboarding request of <b>").append(esc(r.getOrganization())).append("</b> has a new status: ")
                .append(esc(status.label())).append(".</p>");
        switch (event) {
            case REJECTED -> html.append("<p>Rejection cause: ").append(esc(r.getRejectionCause())).append("</p>");
            case REVISION_REQUESTED -> html.append("<p>The notary asks you to revise the request.</p>");
            case RETURNED_FOR_CORRECTION -> html.append("<p>A required validation rule did not pass. Please correct"
                    + " the request and submit it again.</p>");
            case APPROVED -> html.append("<p>Your organisation is onboarded.</p>");
            default -> { }
        }
        html.append(link(r.getId()));
        add(r.getApplicantEmail(), ROLE_APPLICANT, r.getOrganization() + " - Onboarding Request " + event.subject,
                page(html.toString()));
    }

    private void add(String recipient, String role, String subject, String body) {
        OutboxEntity o = new OutboxEntity();
        Instant now = Instant.now();
        o.setId(UUID.randomUUID());
        o.setRecipient(recipient);
        o.setRecipientRole(role);
        o.setSubject(subject.replaceAll("[\\r\\n]+", " "));
        o.setBody(body);
        o.setStatus("PENDING");
        o.setAttempts(0);
        o.setNextAttemptAt(now);
        o.setCreatedAt(now);
        outbox.save(o);
    }

    private String link(UUID requestId) {
        String base = props.mail() == null ? null : props.mail().uiUrl();
        if (base == null || base.isBlank()) {
            return "";
        }
        String url = base.replaceAll("/+$", "") + "/requests/" + requestId;
        return "<p><a href=\"" + esc(url) + "\">Open the onboarding request</a></p>";
    }

    private static String fullName(RequestEntity r) {
        String name = ((r.getApplicantFirstName() == null ? "" : r.getApplicantFirstName()) + " "
                + (r.getApplicantLastName() == null ? "" : r.getApplicantLastName())).strip();
        return name.isEmpty() ? r.getApplicantUsername() : name;
    }

    private static String page(String inner) {
        return "<!DOCTYPE html><html><body>" + inner + "</body></html>";
    }

    static String esc(String s) {
        return s == null ? "" : HtmlUtils.htmlEscape(s);
    }
}
