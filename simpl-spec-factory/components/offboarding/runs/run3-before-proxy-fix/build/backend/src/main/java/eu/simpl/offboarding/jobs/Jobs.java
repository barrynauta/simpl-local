package eu.simpl.offboarding.jobs;

import eu.simpl.offboarding.api.RecordLog;
import eu.simpl.offboarding.client.Http;
import eu.simpl.offboarding.client.Neighbours;
import eu.simpl.offboarding.config.AppClock;
import eu.simpl.offboarding.config.OffboardingProperties;
import eu.simpl.offboarding.domain.EmailRenderer;
import eu.simpl.offboarding.domain.Model.Participant;
import eu.simpl.offboarding.domain.Model.ParticipantStatus;
import eu.simpl.offboarding.domain.Model.Result;
import eu.simpl.offboarding.store.Store;
import eu.simpl.offboarding.store.Store.End;
import eu.simpl.offboarding.store.Store.OpenStart;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** The jobs (E107, Q107, Q108): request expiry, recovery of open attempts (AD-24), outbox relay, retention (D123). */
@Component
public class Jobs {
    private static final Logger LOG = LoggerFactory.getLogger(Jobs.class);
    private final Store store;
    private final Neighbours neighbours;
    private final EmailRenderer email;
    private final MailPublisher publisher;
    private final RecordLog recordLog;
    private final AppClock clock;
    private final OffboardingProperties props;
    private final MeterRegistry registry;
    private final String owner = UUID.randomUUID().toString();

    public Jobs(Store store, Neighbours neighbours, EmailRenderer email, MailPublisher publisher, RecordLog recordLog,
                AppClock clock, OffboardingProperties props, MeterRegistry registry) {
        this.store = store;
        this.neighbours = neighbours;
        this.email = email;
        this.publisher = publisher;
        this.recordLog = recordLog;
        this.clock = clock;
        this.props = props;
        this.registry = registry;
    }

    @Scheduled(fixedDelayString = "${offboarding.expiry-job-interval}", initialDelayString = "PT5S")
    public void expire() {
        run("expiry", () -> store.expire(null, clock.now()));
    }

    @Scheduled(fixedDelayString = "${offboarding.recovery-job-interval}", initialDelayString = "PT5S")
    public void recover() {
        run("recovery", () -> {
            if (!store.jobLock("recovery", owner, Instant.now().plusSeconds(60))) {
                return 0;
            }
            int n = 0;
            for (OpenStart s : store.openStarts(Instant.now().minus(props.lockTtl()))) {
                n += recoverOne(s) ? 1 : 0;
            }
            return n;
        });
    }

    @Scheduled(fixedDelayString = "${offboarding.outbox-relay-interval}", initialDelayString = "PT3S")
    public void relay() {
        run("outbox", () -> {
            int n = 0;
            for (Store.Mail m : store.queuedMail(50)) {
                if (!publisher.publish(m)) {
                    break;
                }
                store.markSent(m.offboardingId(), clock.now());
                n++;
            }
            return n;
        });
    }

    @Scheduled(fixedDelayString = "${offboarding.retention-job-interval}", initialDelayString = "PT60S")
    public void retention() {
        run("retention", this::purge);
    }

    int purge() throws Exception {
        Instant cutoff = clock.now().minus(props.auditRetention());
        String url = props.retentionDbUser() == null ? null : System.getenv("OFFBOARDING_DB_URL");
        if (url == null) {
            return 0;
        }
        try (Connection c = DriverManager.getConnection(url, props.retentionDbUser(), props.retentionDbPassword());
             PreparedStatement ps = c.prepareStatement("select purge_attempts(?)")) {
            ps.setTimestamp(1, Timestamp.from(cutoff));
            try (ResultSet rs = ps.executeQuery()) {
                int n = rs.next() ? rs.getInt(1) : 0;
                LOG.info("Retention purge removed {} attempt entries older than {}", n, cutoff);
                return n;
            }
        }
    }

    /** Closes one open start entry from the status read back (AD-24, V2, A38). */
    boolean recoverOne(OpenStart s) {
        Participant p;
        try {
            p = neighbours.getParticipant(s.participantId(), props.callTimeout());
        } catch (Http.NoAnswer e) {
            return false;
        }
        if (p == null || p.status() == ParticipantStatus.ACTIVE) {
            store.closeVoid(s.id(), s.participantId(), clock.now());
            return true;
        }
        Instant now = clock.now();
        boolean done = p.status() == ParticipantStatus.OFFBOARDED;
        Result result = !done ? Result.INTERRUPTED : s.forced() != null ? Result.FORCED : Result.COMPLETED;
        End end = new End(result, p.status(), now, 0, 0, List.of(), 0, true, null);
        EmailRenderer.Email mail = done ? email.render(p.organization(), p.id(), s.id(), now) : null;
        String correlation = MDC.get("correlationId");
        boolean written = store.writeEnd(s.id(), s.participantId(), end, mail == null ? null : mail.subject(),
                mail == null ? null : mail.message(), s.recipient() == null, correlation);
        if (!written) {
            store.writeEnd(s.id(), s.participantId(), new End(Result.INTERRUPTED, p.status(), now, 0, 0, List.of(), 0,
                    true, "ANOTHER_ATTEMPT_COMPLETED"), null, null, true, correlation);
        }
        store.findAttempt(s.id()).ifPresent(recordLog::log);
        return true;
    }

    /** A job run with its own correlation id (D127) and its metrics (Q108). */
    private void run(String job, JobBody body) {
        MDC.put("correlationId", UUID.randomUUID().toString());
        try {
            int items = body.run();
            registry.counter("offboarding_job_runs", "job", job).increment();
            registry.counter("offboarding_job_items", "job", job).increment(items);
        } catch (Exception e) {
            registry.counter("offboarding_job_failures", "job", job).increment();
            LOG.warn("Job {} failed: {}", job, e.toString());
        } finally {
            MDC.remove("correlationId");
        }
    }

    @FunctionalInterface
    interface JobBody {
        int run() throws Exception;
    }
}
