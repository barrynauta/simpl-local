package eu.simpl.onboarding.notification;

import eu.simpl.onboarding.config.OnboardingProperties;
import eu.simpl.onboarding.domain.OnboardingStatus;
import eu.simpl.onboarding.integration.KeycloakAdminClient;
import eu.simpl.onboarding.persistence.RequestEntity;
import eu.simpl.onboarding.security.Roles;
import jakarta.mail.internet.MimeMessage;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.Executor;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.util.HtmlUtils;

/**
 * E-mails on status changes (decision D20): sent after the status change is committed, retried 3 times with backoff,
 * then logged; a failed send never undoes the change. NOTARY users get one e-mail on every move to IN_REVIEW; the
 * applicant gets one on APPROVED, REJECTED (with the cause), revision requested and returned for correction. Inserted
 * values are HTML-escaped. Pattern: transactional outbox light (after-commit hook) with retry.
 */
@Service
public class NotificationService {

    private static final Logger LOG = LoggerFactory.getLogger(NotificationService.class);
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern(
                    "d MMMM yyyy, HH:mm 'UTC'", Locale.ENGLISH)
            .withZone(ZoneOffset.UTC);
    private static final int RETRIES = 3;

    private final JavaMailSender mailSender;
    private final KeycloakAdminClient keycloak;
    private final Executor executor;
    private final OnboardingProperties properties;
    private final long backoffMillis;

    @org.springframework.beans.factory.annotation.Autowired
    public NotificationService(
            JavaMailSender mailSender,
            KeycloakAdminClient keycloak,
            @Qualifier("mailExecutor") Executor executor,
            OnboardingProperties properties) {
        this(mailSender, keycloak, executor, properties, 1000);
    }

    NotificationService(
            JavaMailSender mailSender,
            KeycloakAdminClient keycloak,
            Executor executor,
            OnboardingProperties properties,
            long backoffMillis) {
        this.mailSender = mailSender;
        this.keycloak = keycloak;
        this.executor = executor;
        this.properties = properties;
        this.backoffMillis = backoffMillis;
    }

    /** Facts of a request needed for the e-mails, copied while the transaction is open. */
    public record RequestFacts(
            UUID id,
            String organization,
            String createdOn,
            String applicantEmail,
            String applicantFirstName,
            OnboardingStatus status,
            String rejectionCause) {

        public static RequestFacts of(RequestEntity r) {
            return new RequestFacts(
                    r.getId(),
                    r.getOrganization(),
                    DATE.format(r.getCreatedAt()),
                    r.getApplicantEmail(),
                    r.getApplicantFirstName(),
                    r.getStatus(),
                    r.getRejectionCause());
        }
    }

    /**
     * Sends the e-mails of a status change once the surrounding transaction has committed.
     *
     * @param request the request after the change
     */
    public void statusChanged(RequestEntity request) {
        RequestFacts facts = RequestFacts.of(request);
        Runnable send = () -> executor.execute(() -> deliver(facts));
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    send.run();
                }
            });
        } else {
            send.run();
        }
    }

    void deliver(RequestFacts facts) {
        if (facts.status() == OnboardingStatus.IN_REVIEW) {
            MailMessage message = notaryMessage(facts, properties.uiBaseUrl());
            sendWithRetry(() -> keycloak.emailsOfRole(Roles.NOTARY), message, facts.id());
        }
        if (facts.status() != OnboardingStatus.EVALUATING
                && facts.status() != OnboardingStatus.IN_REVIEW
                && facts.applicantEmail() != null) {
            MailMessage message = applicantMessage(facts, properties.uiBaseUrl());
            sendWithRetry(() -> List.of(facts.applicantEmail()), message, facts.id());
        }
    }

    private void sendWithRetry(Supplier<List<String>> recipients, MailMessage message, UUID requestId) {
        for (int attempt = 0; attempt <= RETRIES; attempt++) {
            try {
                for (String to : recipients.get()) {
                    send(to, message);
                }
                return;
            } catch (RuntimeException e) {
                if (attempt == RETRIES) {
                    LOG.atError()
                            .addKeyValue("onboardingRequestId", requestId)
                            .setMessage("E-mail could not be sent after retries")
                            .setCause(e)
                            .log();
                    return;
                }
                sleep(backoffMillis << attempt);
            }
        }
    }

    private void send(String to, MailMessage message) {
        MimeMessage mime = mailSender.createMimeMessage();
        try {
            MimeMessageHelper helper = new MimeMessageHelper(mime, true, "UTF-8");
            helper.setFrom(properties.mailFrom());
            helper.setTo(to);
            helper.setSubject(message.subject());
            helper.setText(message.text(), message.html());
        } catch (jakarta.mail.MessagingException e) {
            throw new IllegalStateException("The e-mail could not be built", e);
        }
        mailSender.send(mime);
    }

    private static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    static MailMessage notaryMessage(RequestFacts f, String uiBaseUrl) {
        String link = uiBaseUrl + "/onboarding/administration/" + f.id();
        String subject = f.organization() + " - Onboarding Request Ready for Review";
        String text = "Dear colleague,\n\nThe onboarding request for " + f.organization() + ", created on "
                + f.createdOn() + " is ready for review.\nNew status: "
                + f.status().label()
                + "\n\nTo review the request, open the following link: " + link + "\n\nThank you\n";
        String html = "<p>Dear colleague,</p><p>The onboarding request for <b>" + esc(f.organization())
                + "</b>, created on " + esc(f.createdOn()) + " is ready for review.</p><p>New status: "
                + esc(f.status().label()) + "</p><p>To review the request, open the following link: <a href=\""
                + esc(link) + "\">" + esc(link) + "</a></p><p>Thank you</p>";
        return new MailMessage(subject, text, html);
    }

    static MailMessage applicantMessage(RequestFacts f, String uiBaseUrl) {
        String link = uiBaseUrl + "/onboarding/application/onboarding-requests/" + f.id();
        String label = f.status().label();
        String name = f.applicantFirstName() == null ? "applicant" : f.applicantFirstName();
        String cause =
                f.status() == OnboardingStatus.REJECTED && f.rejectionCause() != null ? f.rejectionCause() : null;
        String subject = f.organization() + " - Onboarding Request " + label;
        String text = "Dear " + name + ",\n\nYour onboarding request for " + f.organization() + ", created on "
                + f.createdOn() + " has been updated to " + label + "."
                + (cause == null ? "" : "\nRejection cause: " + cause)
                + "\n\nTo review the request, open the following link: " + link + "\n\nThank you\n";
        String html = "<p>Dear " + esc(name) + ",</p><p>Your onboarding request for <b>" + esc(f.organization())
                + "</b>, created on " + esc(f.createdOn()) + " has been updated to <b>" + esc(label) + "</b>.</p>"
                + (cause == null ? "" : "<p>Rejection cause: " + esc(cause) + "</p>")
                + "<p>To review the request, open the following link: <a href=\"" + esc(link) + "\">" + esc(link)
                + "</a></p><p>Thank you</p>";
        return new MailMessage(subject, text, html);
    }

    private static String esc(String value) {
        return HtmlUtils.htmlEscape(value == null ? "" : value, "UTF-8");
    }
}
