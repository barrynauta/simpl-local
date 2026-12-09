package eu.europa.ec.simpl.offboarding.jobs;

import eu.europa.ec.simpl.offboarding.client.CallContext;
import eu.europa.ec.simpl.offboarding.config.OffboardingProperties;
import eu.europa.ec.simpl.offboarding.domain.DomainClock;
import eu.europa.ec.simpl.offboarding.service.OffboardingService;
import eu.europa.ec.simpl.offboarding.store.Store;
import io.micrometer.core.instrument.MeterRegistry;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.ThreadContext;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

/** The scheduled jobs (D140): expiry, recovery, outbox relay, retention; each under a database lock. */
@Component
public class Jobs {
    private static final Logger LOG = LogManager.getLogger(Jobs.class);
    private static final JsonMapper JSON = JsonMapper.builder().build();
    private final Store store;
    private final DomainClock clock;
    private final OffboardingService offboarding;
    private final KafkaTemplate<String, String> kafka;
    private final OffboardingProperties props;
    private final MeterRegistry registry;
    private final String dbUrl;
    private final String retentionUser;
    private final String retentionPassword;

    public Jobs(
            Store store,
            DomainClock clock,
            OffboardingService offboarding,
            KafkaTemplate<String, String> kafka,
            OffboardingProperties props,
            MeterRegistry registry,
            @Value("${spring.datasource.url}") String dbUrl,
            @Value("${offboarding.retention-user:}") String retentionUser,
            @Value("${offboarding.retention-password:}") String retentionPassword) {
        this.store = store;
        this.clock = clock;
        this.offboarding = offboarding;
        this.kafka = kafka;
        this.props = props;
        this.registry = registry;
        this.dbUrl = dbUrl;
        this.retentionUser = retentionUser;
        this.retentionPassword = retentionPassword;
    }

    private void run(String job, JobBody body) {
        String id = UUID.randomUUID().toString();
        ThreadContext.put("correlationId", id);
        registry.counter("offboarding_job_runs_total", "job", job).increment();
        try {
            int items = body.run(id);
            registry.counter("offboarding_job_items_total", "job", job).increment(items);
        } catch (RuntimeException e) {
            registry.counter("offboarding_job_failures_total", "job", job).increment();
            LOG.warn("job {} failed: {}", job, e.getClass().getSimpleName());
        } finally {
            ThreadContext.remove("correlationId");
        }
    }

    interface JobBody {
        int run(String correlationId);
    }

    @Scheduled(fixedDelayString = "${offboarding.expiry-job-interval}", initialDelayString = "PT5S")
    @SchedulerLock(name = "expiry", lockAtMostFor = "PT1M")
    public void expiry() {
        run("expiry", id -> store.expire(clock.now(), null));
    }

    @Scheduled(fixedDelayString = "${offboarding.recovery-job-interval}", initialDelayString = "PT5S")
    @SchedulerLock(name = "recovery", lockAtMostFor = "PT5M")
    public void recovery() {
        run("recovery", id -> {
            // Every open attempt gets its turn in each round, page by page: with one page only, 20 attempts whose
            // status cannot be read blocked all newer ones for good (REG-005, off-boarding run 6).
            int n = 0;
            Store.Start after = null;
            for (int page = 0; page < 50; page++) {
                List<Store.OpenAttempt> open = store.openAttempts(after, 20);
                for (Store.OpenAttempt a : open) {
                    offboarding.recover(
                            a, new CallContext(id, null, null, Instant.now().plus(props.callDeadline())));
                    n++;
                }
                if (open.size() < 20) {
                    break;
                }
                after = open.get(open.size() - 1).start();
            }
            return n;
        });
    }

    @Scheduled(fixedDelayString = "${offboarding.outbox-relay-interval}", initialDelayString = "PT3S")
    @SchedulerLock(name = "relay", lockAtMostFor = "PT2M")
    public void relay() {
        run("relay", id -> store.tx().execute(t -> {
            int n = 0;
            for (Store.OutboxRow row : store.claimQueued(50)) {
                ObjectNode msg = JSON.createObjectNode();
                msg.put("channel", "email");
                msg.put("to", row.recipient());
                msg.put("subject", row.subject());
                msg.put("message", row.body());
                ProducerRecord<String, String> rec =
                        new ProducerRecord<>(props.kafkaTopic(), row.participantId(), JSON.writeValueAsString(msg));
                rec.headers().add("eventId", row.id().toString().getBytes(StandardCharsets.UTF_8));
                rec.headers().add("offboardingId", row.attemptId().toString().getBytes(StandardCharsets.UTF_8));
                if (row.correlationId() != null) {
                    rec.headers().add("correlationId", row.correlationId().getBytes(StandardCharsets.UTF_8));
                }
                if (row.traceparent() != null) {
                    rec.headers().add("traceparent", row.traceparent().getBytes(StandardCharsets.UTF_8));
                }
                try {
                    kafka.send(rec).get(10, TimeUnit.SECONDS);
                } catch (Exception e) {
                    LOG.warn("relay: Kafka not available, the notice stays QUEUED");
                    return n;
                }
                store.markSent(row.id());
                n++;
            }
            return n;
        }));
    }

    @Scheduled(fixedDelayString = "${offboarding.retention-job-interval:PT1H}", initialDelayString = "PT30S")
    @SchedulerLock(name = "retention", lockAtMostFor = "PT10M")
    public void retention() {
        if (retentionUser == null || retentionUser.isBlank()) {
            return;
        }
        run("retention", id -> {
            DriverManagerDataSource ds = new DriverManagerDataSource(dbUrl, retentionUser, retentionPassword);
            Instant cutoff = Instant.now()
                    .minus(java.time.Duration.ofDays(props.auditRetention().toDays()));
            Integer n = new JdbcTemplate(ds)
                    .queryForObject("SELECT purge_attempts(?)", Integer.class, java.sql.Timestamp.from(cutoff));
            LOG.info("retention: {} attempt entries purged", n);
            return n == null ? 0 : n;
        });
    }
}
