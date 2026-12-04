package eu.simpl.onboarding.jobs;

import eu.simpl.onboarding.client.KeycloakAdminClient;
import eu.simpl.onboarding.config.OnboardingProperties;
import eu.simpl.onboarding.persistence.OutboxEntity;
import eu.simpl.onboarding.persistence.Repositories;
import eu.simpl.onboarding.service.MailOutbox;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.mail.internet.MimeMessage;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

/** Sends the outbox (D71): three retries with backoff per row, then the row is marked FAILED and logged (D20). */
@Component
public class MailJob {

    private static final Logger LOG = LoggerFactory.getLogger(MailJob.class);
    static final int MAX_ATTEMPTS = 4;

    private final Repositories.Outbox outbox;
    private final JavaMailSender sender;
    private final KeycloakAdminClient keycloak;
    private final OnboardingProperties props;
    private final TransactionTemplate tx;
    private final MeterRegistry meters;

    public MailJob(Repositories.Outbox outbox, JavaMailSender sender, KeycloakAdminClient keycloak,
                   OnboardingProperties props, TransactionTemplate tx, MeterRegistry meters) {
        this.outbox = outbox;
        this.sender = sender;
        this.keycloak = keycloak;
        this.props = props;
        this.tx = tx;
        this.meters = meters;
    }

    @Scheduled(fixedDelayString = "${onboarding.mail-job-interval}", initialDelayString = "PT3S")
    @SchedulerLock(name = "mail", lockAtMostFor = "PT5M")
    public void send() {
        List<OutboxEntity> due;
        try {
            due = tx.execute(s -> outbox.findDue(Instant.now(), PageRequest.of(0, 50)));
        } catch (RuntimeException e) {
            meters.counter("onboarding.job.runs", "job", "mail", "outcome", "failure").increment();
            LOG.warn("mail job failed: {}", e.toString());
            return;
        }
        int sent = 0;
        for (OutboxEntity o : due) {
            try {
                deliver(o);
                o.setStatus("SENT");
                sent++;
            } catch (RuntimeException e) {
                o.setAttempts(o.getAttempts() + 1);
                o.setLastError(e.getClass().getSimpleName());
                if (o.getAttempts() >= MAX_ATTEMPTS) {
                    o.setStatus("FAILED");
                    meters.counter("onboarding.job.failures", "job", "mail").increment();
                    LOG.error("e-mail {} failed after {} attempts: {}", o.getId(), o.getAttempts(), e.toString());
                } else {
                    Duration backoff = props.mailJobInterval().multipliedBy(1L << o.getAttempts());
                    o.setNextAttemptAt(Instant.now().plus(backoff));
                }
            }
            try {
                tx.executeWithoutResult(s -> outbox.save(o));
            } catch (RuntimeException e) {
                LOG.warn("could not update outbox row {}: {}", o.getId(), e.toString());
            }
        }
        meters.counter("onboarding.job.runs", "job", "mail", "outcome", "success").increment();
        meters.counter("onboarding.job.items", "job", "mail").increment(sent);
    }

    private void deliver(OutboxEntity o) {
        List<String> to = MailOutbox.ROLE_NOTARY.equals(o.getRecipientRole()) && o.getRecipient() == null
                ? keycloak.notaryEmails() : List.of(o.getRecipient());
        for (String recipient : to) {
            try {
                MimeMessage message = sender.createMimeMessage();
                MimeMessageHelper helper = new MimeMessageHelper(message, false, StandardCharsets.UTF_8.name());
                helper.setFrom(props.mail().from());
                helper.setTo(recipient);
                helper.setSubject(o.getSubject());
                helper.setText(o.getBody(), true);
                sender.send(message);
            } catch (jakarta.mail.MessagingException e) {
                throw new IllegalStateException(e);
            }
        }
    }
}
