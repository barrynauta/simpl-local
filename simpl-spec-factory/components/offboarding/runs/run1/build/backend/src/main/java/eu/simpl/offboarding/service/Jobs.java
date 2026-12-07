package eu.simpl.offboarding.service;

import eu.simpl.offboarding.client.Neighbours;
import eu.simpl.offboarding.client.Neighbours.ParticipantRead;
import eu.simpl.offboarding.config.OffboardingProperties;
import eu.simpl.offboarding.domain.Domain.NotificationState;
import eu.simpl.offboarding.domain.Domain.Offboarding;
import eu.simpl.offboarding.domain.Domain.ParticipantStatus;
import eu.simpl.offboarding.domain.Domain.Result;
import eu.simpl.offboarding.store.Store;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.function.IntSupplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

/**
 * Jobs (E110): forced request expiry (D112), recovery of attempts without end entry (AD-24), outbox relay (AD-13).
 * Each run takes a PostgreSQL advisory lock, so one instance runs it while several share the store (Q105).
 */
@Component
public class Jobs {
    private static final Logger LOG = LoggerFactory.getLogger(Jobs.class);

    private final Store store;
    private final JdbcClient db;
    private final Neighbours neighbours;
    private final EmailRenderer email;
    private final KafkaTemplate<String, String> kafka;
    private final ObjectMapper json;
    private final OffboardingProperties p;
    private final MeterRegistry meters;

    public Jobs(Store store, JdbcClient db, Neighbours neighbours, EmailRenderer email,
                KafkaTemplate<String, String> kafka, ObjectMapper json, OffboardingProperties p,
                MeterRegistry meters) {
        this.store = store;
        this.db = db;
        this.neighbours = neighbours;
        this.email = email;
        this.kafka = kafka;
        this.json = json;
        this.p = p;
        this.meters = meters;
    }

    @Scheduled(fixedDelayString = "${offboarding.expiry-job-interval}", initialDelayString = "PT5S")
    public void expireRequests() {
        runLocked("expiry", 71001, () -> store.expireRequests(null));
    }

    @Scheduled(fixedDelayString = "${offboarding.recovery-job-interval}", initialDelayString = "PT5S")
    public void recover() {
        runLocked("recovery", 71002, () -> {
            int n = 0;
            for (Store.OpenStart s : store.openStartsWithoutLock(50)) {
                n += recoverOne(s) ? 1 : 0;
            }
            return n;
        });
    }

    boolean recoverOne(Store.OpenStart s) {
        ParticipantRead read = neighbours.readParticipant(s.participantId(), p.callTimeout());
        if (read.failed() || read.notFound()) {
            return false;
        }
        Offboarding start = store.readRecord(s.record(), Offboarding.class);
        boolean offboarded = read.participant().status() == ParticipantStatus.OFFBOARDED;
        Result result = !offboarded ? Result.INTERRUPTED
                : start.forcedRequest() != null ? Result.FORCED : Result.COMPLETED;
        boolean held = store.heldEmail(s.offboardingId()).isPresent();
        NotificationState n = !offboarded ? NotificationState.NOT_APPLICABLE
                : held ? NotificationState.QUEUED : NotificationState.NO_ADDRESS;
        Instant finishedAt = Instant.now().truncatedTo(ChronoUnit.MILLIS);
        Offboarding end = new Offboarding(start.id(), start.participantId(), read.participant().status(),
                start.requestedBy(), start.requestedAt(), finishedAt, start.reason(), result, start.checks(), 0, 0, 0,
                List.of(), 0, n, true, start.forcedRequest());
        store.tx().executeWithoutResult(t -> {
            store.insertEntry(end.id(), end.participantId(), "END", result.name(), null, end);
            if (n == NotificationState.QUEUED) {
                EmailRenderer.Email e = email.render(read.participant().organization(), end.participantId(), end.id(),
                        finishedAt);
                store.releaseEmail(end.id(), e.subject(), e.message());
            } else {
                store.dropEmail(end.id());
            }
        });
        LOG.atInfo().addKeyValue("offboarding", json.writeValueAsString(end)).log("off-boarding attempt recovered");
        return true;
    }

    @Scheduled(fixedDelayString = "${offboarding.outbox-relay-interval}", initialDelayString = "PT5S")
    public void relay() {
        runLocked("outbox", 71003, () -> {
            int n = 0;
            for (Store.QueuedEmail e : store.queuedEmails(50)) {
                Map<String, Object> msg = new LinkedHashMap<>();
                msg.put("channel", "email");
                msg.put("to", e.recipient());
                msg.put("subject", e.subject());
                msg.put("message", e.body());
                try {
                    kafka.send(p.kafkaTopic(), e.offboardingId().toString(), json.writeValueAsString(msg))
                            .get(10, TimeUnit.SECONDS);
                } catch (Exception ex) {
                    if (ex instanceof InterruptedException) {
                        Thread.currentThread().interrupt();
                    }
                    throw new IllegalStateException("Kafka not available", ex);
                }
                store.markSent(e.offboardingId());
                n++;
            }
            return n;
        });
    }

    private void runLocked(String job, long key, IntSupplier body) {
        try {
            Integer items = store.tx().execute(t -> {
                Boolean got = db.sql("SELECT pg_try_advisory_xact_lock(?)").param(key).query(Boolean.class).single();
                return Boolean.TRUE.equals(got) ? body.getAsInt() : -1;
            });
            if (items != null && items >= 0) {
                meters.counter("offboarding_job_runs_total", "job", job).increment();
                meters.counter("offboarding_job_items_total", "job", job).increment(items);
            }
        } catch (RuntimeException e) {
            meters.counter("offboarding_job_failures_total", "job", job).increment();
            LOG.warn("job {} failed: {}", job, e.getMessage());
        }
    }
}
