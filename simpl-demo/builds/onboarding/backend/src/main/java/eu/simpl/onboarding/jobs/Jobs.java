package eu.simpl.onboarding.jobs;

import eu.simpl.onboarding.config.OnboardingProperties;
import eu.simpl.onboarding.domain.RequestStatus;
import eu.simpl.onboarding.integration.KeycloakAdmin;
import eu.simpl.onboarding.logging.BusinessLog;
import eu.simpl.onboarding.service.Mailer;
import eu.simpl.onboarding.service.RequestService;
import eu.simpl.onboarding.service.WorkflowService;
import eu.simpl.onboarding.store.Db;
import eu.simpl.onboarding.store.OutboxStore;
import eu.simpl.onboarding.store.OutboxStore.MailRow;
import eu.simpl.onboarding.store.RequestStore;
import eu.simpl.onboarding.store.RequestStore.RequestRow;
import eu.simpl.onboarding.web.TraceContext;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.mail.internet.MimeMessage;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Background jobs (E7, Q7): each run takes a database lock so one replica runs it. A failing run logs at ERROR level
 * and leaves no half-done change (SIMPL-10115/AC4, SIMPL-12206/AC3).
 */
@Component
public class Jobs {

    private static final Logger LOG = LoggerFactory.getLogger(Jobs.class);
    private static final int BATCH = 200;
    private static final int MAX_MAIL_ATTEMPTS = 4;

    private final RequestStore requests;
    private final OutboxStore outbox;
    private final WorkflowService workflow;
    private final KeycloakAdmin keycloak;
    private final JavaMailSender mail;
    private final BusinessLog log;
    private final TransactionTemplate tx;
    private final OnboardingProperties props;
    private final MeterRegistry meters;

    public Jobs(
            RequestStore requests,
            OutboxStore outbox,
            WorkflowService workflow,
            KeycloakAdmin keycloak,
            JavaMailSender mail,
            BusinessLog log,
            TransactionTemplate tx,
            OnboardingProperties props,
            MeterRegistry meters) {
        this.requests = requests;
        this.outbox = outbox;
        this.workflow = workflow;
        this.keycloak = keycloak;
        this.mail = mail;
        this.log = log;
        this.tx = tx;
        this.props = props;
        this.meters = meters;
    }

    private void run(String job, Supplier<Integer> body) {
        TraceContext.startNew();
        try {
            int handled = body.get();
            meters.counter("onboarding.job.runs", "job", job).increment();
            meters.counter("onboarding.job.items", "job", job).increment(handled);
        } catch (RuntimeException e) {
            meters.counter("onboarding.job.failures", "job", job).increment();
            LOG.error("Job {} failed: {}", job, e.getMessage());
        } finally {
            MDC.clear();
        }
    }

    @Scheduled(fixedDelayString = "${onboarding.expiry-job-interval}", initialDelayString = "PT5S")
    @SchedulerLock(name = "expiry", lockAtMostFor = "PT5M")
    public void expiry() {
        run("expiry", () -> {
            List<UUID> ids = requests.expired(props.expiryHourLength(), BATCH);
            ids.forEach(workflow::expire);
            return ids.size();
        });
    }

    @Scheduled(fixedDelayString = "${onboarding.stuck-job-interval}", initialDelayString = "PT5S")
    @SchedulerLock(name = "stuck-evaluation", lockAtMostFor = "PT5M")
    public void stuckEvaluations() {
        run("stuck-evaluation", () -> {
            Instant olderThan = Instant.now().minus(props.evaluationTimeout());
            List<UUID> ids = requests.inStatusSince(RequestStatus.EVALUATING, olderThan, BATCH);
            ids.forEach(id -> workflow.releaseStuck(id, olderThan));
            return ids.size();
        });
    }

    /** D13: REJECTED requests past the retention period; the last request of an applicant takes the account along. */
    @Scheduled(fixedDelayString = "${onboarding.retention-job-interval}", initialDelayString = "PT10S")
    @SchedulerLock(name = "retention", lockAtMostFor = "PT10M")
    public void retention() {
        run("retention", () -> {
            List<UUID> ids =
                    requests.inStatusSince(RequestStatus.REJECTED, Instant.now().minus(props.retentionPeriod()), BATCH);
            int handled = 0;
            for (UUID id : ids) {
                RequestRow r = requests.find(id).orElse(null);
                if (r == null) {
                    continue;
                }
                if (requests.countOfOwner(r.ownerSub()) == 1) {
                    try {
                        keycloak.deleteUser(r.ownerSub());
                    } catch (RuntimeException e) {
                        LOG.error("Retention: account of request {} could not be deleted; retry next run", id);
                        continue;
                    }
                    log.accountDeleted(r.ownerSub(), id);
                }
                tx.executeWithoutResult(s -> requests.delete(id));
                log.requestDeleted(BusinessLog.Actor.SYSTEM, RequestService.facts(r));
                handled++;
            }
            return handled;
        });
    }

    /** D13: accounts marked by DELETE /tier1/v2/user lose their open requests, then the Keycloak account. */
    @Scheduled(fixedDelayString = "${onboarding.account-deletion-job-interval}", initialDelayString = "PT5S")
    @SchedulerLock(name = "account-deletion", lockAtMostFor = "PT5M")
    public void accountDeletion() {
        run("account-deletion", () -> {
            int handled = 0;
            for (String sub : outbox.accountsToDelete(BATCH)) {
                for (UUID id : requests.openOfOwner(sub)) {
                    RequestRow r = requests.find(id).orElse(null);
                    if (r != null) {
                        tx.executeWithoutResult(s -> requests.delete(id));
                        log.requestDeleted(BusinessLog.Actor.SYSTEM, RequestService.facts(r));
                    }
                }
                try {
                    keycloak.deleteUser(sub);
                } catch (RuntimeException e) {
                    LOG.error("Account deletion failed; retry next run");
                    continue;
                }
                outbox.accountDeleted(sub);
                log.accountDeleted(sub, null);
                handled++;
            }
            return handled;
        });
    }

    /** D71: sends the outbox; role mails are expanded to one mail per user; 3 retries with backoff, then FAILED. */
    @Scheduled(fixedDelayString = "${onboarding.mail-job-interval}", initialDelayString = "PT5S")
    @SchedulerLock(name = "mail-outbox", lockAtMostFor = "PT5M")
    public void mailOutbox() {
        run("mail-outbox", () -> {
            int handled = 0;
            for (MailRow row : outbox.due(BATCH)) {
                if (row.recipient().startsWith(Mailer.ROLE_PREFIX)) {
                    expand(row);
                } else {
                    send(row);
                }
                handled++;
            }
            return handled;
        });
    }

    private void expand(MailRow row) {
        String role = row.recipient().substring(Mailer.ROLE_PREFIX.length());
        try {
            List<MailRow> expanded = keycloak.usersWithRole(role).stream()
                    .map(u -> new MailRow(null, u.email(), u.firstName(), row.subject(), row.body(), 0))
                    .toList();
            tx.executeWithoutResult(s -> outbox.replace(row.id(), expanded));
        } catch (RuntimeException e) {
            failed(row, "recipients of role " + role + " could not be read");
        }
    }

    private void send(MailRow row) {
        try {
            MimeMessage message = mail.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, false, StandardCharsets.UTF_8.name());
            helper.setFrom(props.mailFrom());
            helper.setTo(row.recipient());
            helper.setSubject(row.subject());
            helper.setText(row.body().replace(Mailer.FIRST_NAME, Mailer.esc(row.firstName())), true);
            mail.send(message);
            outbox.sent(row.id());
            meters.counter("onboarding.mail.sent").increment();
        } catch (Exception e) {
            failed(row, e.getClass().getSimpleName());
        }
    }

    private void failed(MailRow row, String reason) {
        int attempts = row.attempts() + 1;
        boolean giveUp = attempts >= MAX_MAIL_ATTEMPTS;
        Duration backoff = Duration.ofSeconds(2L << Math.min(attempts, 10));
        outbox.retryLater(row.id(), attempts, Db.now().plus(backoff), giveUp);
        if (giveUp) {
            LOG.error("Mail {} failed after {} attempts: {}", row.id(), attempts, reason);
        } else {
            LOG.warn("Mail {} failed (attempt {}): {}", row.id(), attempts, reason);
        }
    }
}
