package eu.europa.ec.simpl.onboarding.service;

import eu.europa.ec.simpl.onboarding.client.AppriseClient;
import eu.europa.ec.simpl.onboarding.client.KeycloakClient;
import eu.europa.ec.simpl.onboarding.config.OnboardingProperties;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * E-mails of D20: sent after the status change is committed, retried with backoff, and never undo the change. Plain
 * text; the body carries the organisation, the status label and, for a rejection, the cause.
 */
@Component
public class Notifier {

    private static final Logger LOG = LoggerFactory.getLogger(Notifier.class);

    private final AppriseClient apprise;
    private final KeycloakClient keycloak;
    private final OnboardingProperties.Notification cfg;
    private final Executor executor;

    public Notifier(
            AppriseClient apprise,
            KeycloakClient keycloak,
            OnboardingProperties props,
            @Qualifier("mailExecutor") Executor executor) {
        this.apprise = apprise;
        this.keycloak = keycloak;
        this.cfg = props.notification();
        this.executor = executor;
    }

    /** Every NOTARY: the request is ready for review. */
    public void readyForReview(String organization, String label) {
        toNotaries(
                organization + " - Onboarding Request Ready for Review",
                body(organization, label, null, "is ready for review."));
    }

    /** Every NOTARY: the request was approved automatically. */
    public void automaticallyApproved(String organization, String label) {
        toNotaries(
                organization + " - Onboarding Request Automatically Approved",
                body(organization, label, null, "was approved automatically."));
    }

    /** The applicant: their request moved to a new status. */
    public void toApplicant(String email, String organization, String label, String cause, String what) {
        if (email == null || email.isBlank()) {
            return;
        }
        String subject = organization + " - Onboarding Request " + what;
        afterCommit(() -> List.of(email), subject, body(organization, label, cause, "has a new status."));
    }

    private void toNotaries(String subject, String body) {
        afterCommit(keycloak::notaryEmails, subject, body);
    }

    static String body(String organization, String label, String cause, String sentence) {
        StringBuilder sb = new StringBuilder();
        sb.append("Dear user,\n\n");
        sb.append("The onboarding request of ")
                .append(organization)
                .append(' ')
                .append(sentence)
                .append("\n\n");
        sb.append("Status: ").append(label).append('\n');
        if (cause != null) {
            sb.append("Rejection cause: ").append(cause).append('\n');
        }
        sb.append("\nThis message was sent by the Simpl onboarding service.\n");
        return sb.toString();
    }

    private void afterCommit(Supplier<List<String>> recipients, String subject, String body) {
        if (!cfg.enabled()) {
            return;
        }
        Runnable send = () -> executor.execute(() -> deliver(recipients, subject, body));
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

    void deliver(Supplier<List<String>> recipients, String subject, String body) {
        List<String> to;
        try {
            to = recipients.get();
        } catch (RuntimeException e) {
            LOG.error("E-mail '{}' not sent: recipients could not be read: {}", subject, e.getMessage());
            return;
        }
        for (String address : to) {
            sendWithRetry(address, subject, body);
        }
    }

    private void sendWithRetry(String to, String subject, String body) {
        int attempts = Math.max(1, cfg.retries() + 1);
        for (int i = 1; i <= attempts; i++) {
            try {
                apprise.send(to, subject, body);
                return;
            } catch (RuntimeException e) {
                if (i == attempts) {
                    LOG.error("E-mail '{}' not sent after {} attempts: {}", subject, attempts, e.getMessage());
                    return;
                }
                sleep(cfg.backoff().toMillis() * i);
            }
        }
    }

    private static void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
