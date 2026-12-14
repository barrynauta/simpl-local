package eu.europa.ec.simpl.onboarding.notification;

import eu.europa.ec.simpl.onboarding.client.AppriseClient;
import eu.europa.ec.simpl.onboarding.client.KeycloakAdminClient;
import eu.europa.ec.simpl.onboarding.config.OnboardingProperties;
import eu.europa.ec.simpl.onboarding.persistence.OnboardingStatusRepository;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Sends the D20 e-mails through Apprise after the change is committed; a failed send is retried with backoff, then
 * logged, and never undoes the change.
 */
@Service
public class NotificationService {

    private static final Logger LOG = LoggerFactory.getLogger(NotificationService.class);

    private final AppriseClient apprise;
    private final KeycloakAdminClient keycloak;
    private final OnboardingStatusRepository statuses;
    private final OnboardingProperties properties;

    public NotificationService(
            AppriseClient apprise,
            KeycloakAdminClient keycloak,
            OnboardingStatusRepository statuses,
            OnboardingProperties properties) {
        this.apprise = apprise;
        this.keycloak = keycloak;
        this.statuses = statuses;
        this.properties = properties;
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onMail(MailEvent event) {
        if (!properties.notification().enabled()) {
            return;
        }
        try {
            String label = statuses.findByValue(event.status().name())
                    .map(s -> s.getLabel())
                    .orElse(event.status().name().replace('_', ' '));
            String base = stripSlash(properties.uiBaseUrl());
            String applicantLink = base + "/onboarding/application/onboarding-requests/" + event.requestId();
            String notaryLink = base + "/onboarding/administration/onboarding-requests/" + event.requestId();
            switch (event.kind()) {
                case APPLICANT_STATUS -> toApplicant(event, MailComposer.applicantStatus(event, label, applicantLink));
                case APPLICANT_EXPIRED ->
                    toApplicant(
                            event,
                            MailComposer.applicantExpired(event, label, base + "/onboarding/application/request"));
                case NOTARY_REVIEW -> toNotaries(MailComposer.notaryReview(event, label, notaryLink));
                case NOTARY_AUTO_APPROVED -> toNotaries(MailComposer.notaryAutoApproved(event, label, notaryLink));
            }
        } catch (RuntimeException e) {
            LOG.atError()
                    .addKeyValue("onboardingRequestId", String.valueOf(event.requestId()))
                    .log("E-mail of kind {} could not be prepared: {}", event.kind(), e.getMessage());
        }
    }

    private void toApplicant(MailEvent event, MailComposer.Mail mail) {
        if (event.applicantEmail() == null || event.applicantEmail().isBlank()) {
            LOG.warn("Request {} has no applicant e-mail; no mail sent", event.requestId());
            return;
        }
        send(event.applicantEmail(), mail, event);
    }

    private void toNotaries(MailComposer.Mail mail) {
        List<String> recipients = withRetry(keycloak::notaryEmails, "NOTARY lookup");
        if (recipients == null) {
            return;
        }
        for (String to : recipients) {
            send(to, mail, null);
        }
    }

    private void send(String to, MailComposer.Mail mail, MailEvent event) {
        Boolean sent = withRetry(
                () -> {
                    apprise.send(to, mail.subject(), mail.body());
                    return Boolean.TRUE;
                },
                "mail '" + mail.subject() + "'");
        if (sent == null && event != null) {
            LOG.atError()
                    .addKeyValue("onboardingRequestId", event.requestId().toString())
                    .log("E-mail not delivered after retries");
        }
    }

    private <T> T withRetry(java.util.function.Supplier<T> action, String what) {
        int attempts = Math.max(1, properties.notification().maxAttempts());
        long backoff = properties.notification().backoff().toMillis();
        for (int i = 1; i <= attempts; i++) {
            try {
                return action.get();
            } catch (RuntimeException e) {
                LOG.warn("{} failed (attempt {} of {}): {}", what, i, attempts, e.getMessage());
                if (i < attempts) {
                    try {
                        Thread.sleep(backoff * (1L << (i - 1)));
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        return null;
                    }
                }
            }
        }
        return null;
    }

    private static String stripSlash(String u) {
        return u == null ? "" : u.endsWith("/") ? u.substring(0, u.length() - 1) : u;
    }
}
