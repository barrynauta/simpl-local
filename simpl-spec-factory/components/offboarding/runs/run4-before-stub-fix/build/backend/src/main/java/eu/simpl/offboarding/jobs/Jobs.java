package eu.simpl.offboarding.jobs;

import eu.simpl.offboarding.clients.Deadline;
import eu.simpl.offboarding.clients.IdpClient;
import eu.simpl.offboarding.config.DomainClock;
import eu.simpl.offboarding.config.OffboardingProperties;
import eu.simpl.offboarding.domain.Types.ParticipantStatus;
import eu.simpl.offboarding.domain.Types.Result;
import eu.simpl.offboarding.observability.CallContext;
import eu.simpl.offboarding.service.Recorder;
import eu.simpl.offboarding.store.AttemptStore;
import eu.simpl.offboarding.store.ForcedRequestStore;
import eu.simpl.offboarding.store.SupportStores;
import io.micrometer.core.instrument.MeterRegistry;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import java.util.function.IntSupplier;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.jdbc.DataSourceBuilder;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;
import eu.simpl.offboarding.observability.Json;

/**
 * The scheduled jobs (D140, Q107, Q108): forced-request expiry, recovery of attempts without an end entry
 * (AD-24), the outbox relay to Kafka (AD-13, C13) and the audit retention (D123). Each run takes a database lock
 * or claims rows with SKIP LOCKED, so two instances never handle the same item; each run has its own correlation id.
 */
@Component
public class Jobs {

    private static final Logger LOG = LoggerFactory.getLogger(Jobs.class);

    private final ForcedRequestStore requests;
    private final AttemptStore attempts;
    private final SupportStores support;
    private final Recorder recorder;
    private final IdpClient idp;
    private final KafkaTemplate<String, String> kafka;
    private final TransactionTemplate tx;
    private final DomainClock clock;
    private final OffboardingProperties props;
    private final MeterRegistry meters;

    public Jobs(ForcedRequestStore requests, AttemptStore attempts, SupportStores support, Recorder recorder, IdpClient idp,
                KafkaTemplate<String, String> kafka, TransactionTemplate tx, DomainClock clock, OffboardingProperties props, MeterRegistry meters) {
        this.requests = requests;
        this.attempts = attempts;
        this.support = support;
        this.recorder = recorder;
        this.idp = idp;
        this.kafka = kafka;
        this.tx = tx;
        this.clock = clock;
        this.props = props;
        this.meters = meters;
    }

    @Scheduled(fixedDelayString = "${offboarding.expiry-job-interval}", initialDelayString = "PT5S")
    public void expire() {
        run("expiry", 1001L, () -> requests.expireDue(null, clock.now()));
    }

    @Scheduled(fixedDelayString = "${offboarding.recovery-job-interval}", initialDelayString = "PT5S")
    public void recover() {
        run("recovery", 1002L, this::recoverOpen);
    }

    @Scheduled(fixedDelayString = "${offboarding.outbox-relay-interval}", initialDelayString = "PT3S")
    public void relay() {
        run("relay", 1003L, this::publishQueued);
    }

    @Scheduled(fixedDelayString = "${offboarding.retention-job-interval}", initialDelayString = "PT30S")
    public void retention() {
        run("retention", 1004L, this::purge);
    }

    void run(String job, long lockKey, IntSupplier work) {
        CallContext.start(null, null);
        try {
            Integer items = tx.execute(s -> support.tryJobLock(lockKey) ? work.getAsInt() : 0);
            meters.counter("offboarding_job_runs", "job", job).increment();
            meters.counter("offboarding_job_items", "job", job).increment(items == null ? 0 : items);
            if (items != null && items > 0) {
                LOG.info("Job {} handled {} items", job, items);
            }
        } catch (RuntimeException e) {
            meters.counter("offboarding_job_failures", "job", job).increment();
            LOG.warn("Job {} failed: {}", job, e.getClass().getSimpleName());
        } finally {
            CallContext.clear();
        }
    }

    /** Closes attempts whose end entry is missing after the lock expired, from the status read back (AD-24, V2). */
    int recoverOpen() {
        int handled = 0;
        for (AttemptStore.Open open : attempts.openOlderThan(props.lockTtl(), 20)) {
            Optional<ParticipantStatus> status = idp.getStatus(open.participantId(), Deadline.in(Duration.ofSeconds(15)));
            if (status.isEmpty()) {
                continue;
            }
            Instant now = clock.now().truncatedTo(ChronoUnit.MILLIS);
            if (status.get() == ParticipantStatus.ACTIVE) {
                attempts.insertVoid(open.id(), open.participantId(), now);
                support.drop(open.id());
            } else {
                boolean offboarded = status.get() == ParticipantStatus.OFFBOARDED;
                Result result = offboarded ? (open.forced() ? Result.FORCED : Result.COMPLETED) : Result.INTERRUPTED;
                AttemptStore.End end = new AttemptStore.End(open.id(), open.participantId(), result, status.get(), now,
                        0, 0, List.of(), 0, true, null);
                AttemptStore.End written = recorder.writeEnd(end, null);
                LOG.info("Attempt {} closed by the recovery job as {}", open.id(), written.result(),
                        net.logstash.logback.argument.StructuredArguments.keyValue("offboarding",
                                Map.of("id", open.id().toString(), "participantId", open.participantId().toString(),
                                        "result", written.result().name(), "recovered", true)));
            }
            handled++;
        }
        return handled;
    }

    /** Publishes queued e-mails, at least once, with eventId and correlationId headers (C13, D127, D140). */
    int publishQueued() {
        int sent = 0;
        for (SupportStores.Queued q : support.claimQueued(20)) {
            String value = Json.write(Map.of("channel", "email", "to", q.recipient(), "subject", q.subject(), "message", q.body()));
            ProducerRecord<String, String> record = new ProducerRecord<>(props.kafkaTopic(), q.participantId().toString(), value);
            record.headers().add("eventId", q.eventId().toString().getBytes(StandardCharsets.UTF_8));
            record.headers().add("correlationId", nonNull(q.correlationId()).getBytes(StandardCharsets.UTF_8));
            record.headers().add("traceparent", nonNull(q.traceparent()).getBytes(StandardCharsets.UTF_8));
            record.headers().add("offboardingId", q.offboardingId().toString().getBytes(StandardCharsets.UTF_8));
            try {
                kafka.send(record).get(10, TimeUnit.SECONDS);
            } catch (Exception e) {
                if (e instanceof InterruptedException) {
                    Thread.currentThread().interrupt();
                }
                LOG.warn("E-mail of attempt {} not published yet: {}", q.offboardingId(), e.getClass().getSimpleName());
                break;
            }
            support.markSent(q.offboardingId(), Instant.now());
            sent++;
        }
        return sent;
    }

    /** Deletes attempt entries older than the retention through purge_attempts with the retention role (D123). */
    int purge() {
        var dataSource = DataSourceBuilder.create().url(jdbcUrl()).username(props.retentionDbUser())
                .password(props.retentionDbPassword()).build();
        try {
            Instant cutoff = clock.now().atZone(props.zone()).minus(props.retentionPeriod()).toInstant();
            Integer n = JdbcClient.create(dataSource).sql("SELECT purge_attempts(?)")
                    .param(java.sql.Timestamp.from(cutoff)).query(Integer.class).single();
            return n == null ? 0 : n;
        } finally {
            if (dataSource instanceof AutoCloseable closeable) {
                try {
                    closeable.close();
                } catch (Exception e) {
                    LOG.debug("Retention data source not closed");
                }
            }
        }
    }

    private String jdbcUrl() {
        return System.getenv().getOrDefault("OFFBOARDING_DB_URL", "jdbc:postgresql://postgres:5432/offboarding");
    }

    private static String nonNull(String value) {
        return value == null ? "" : value;
    }
}
