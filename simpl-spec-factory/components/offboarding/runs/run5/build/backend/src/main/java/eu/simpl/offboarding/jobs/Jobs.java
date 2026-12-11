package eu.simpl.offboarding.jobs;

import eu.simpl.offboarding.clients.IdentityProviderClient;
import eu.simpl.offboarding.domain.EmailRenderer;
import eu.simpl.offboarding.domain.Enums.ParticipantStatus;
import eu.simpl.offboarding.store.Store;
import eu.simpl.offboarding.support.Ctx;
import eu.simpl.offboarding.support.DomainClock;
import eu.simpl.offboarding.support.Settings;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.annotation.PreDestroy;
import java.nio.charset.StandardCharsets;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Properties;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.serialization.StringSerializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import eu.simpl.offboarding.support.Json;

/**
 * The scheduled jobs (D140): expiry of forced requests, recovery of attempts without an end entry (AD-24),
 * the outbox relay to Kafka (AD-13, C13) and the audit retention (D123). Each runs under a database lock.
 */
@Component
public class Jobs {
  private static final Logger LOG = LoggerFactory.getLogger(Jobs.class);
  private final Store store;
  private final DomainClock clock;
  private final IdentityProviderClient idp;
  private final EmailRenderer renderer;
  private final Settings settings;
  private final MeterRegistry registry;
  private KafkaProducer<String, String> producer;

  public Jobs(Store store, DomainClock clock, IdentityProviderClient idp, EmailRenderer renderer, Settings settings,
      MeterRegistry registry) {
    this.store = store;
    this.clock = clock;
    this.idp = idp;
    this.renderer = renderer;
    this.settings = settings;
    this.registry = registry;
  }

  private void run(String job, long key, java.util.function.IntSupplier body) {
    MDC.put("correlationId", UUID.randomUUID().toString());
    try {
      int[] items = {0};
      if (store.underJobLock(key, () -> items[0] = body.getAsInt())) {
        registry.counter("offboarding.job.runs", "job", job).increment();
        registry.counter("offboarding.job.items", "job", job).increment(items[0]);
      }
    } catch (RuntimeException e) {
      registry.counter("offboarding.job.failures", "job", job).increment();
      LOG.warn("job {} failed: {}", job, e.getMessage());
    } finally {
      MDC.clear();
    }
  }

  @Scheduled(fixedDelayString = "${OFFBOARDING_EXPIRY_JOB_INTERVAL:PT1M}", initialDelayString = "PT5S")
  public void expiry() {
    run("expiry", 7001, () -> store.expireDue(clock.now()));
  }

  @Scheduled(fixedDelayString = "${OFFBOARDING_RECOVERY_JOB_INTERVAL:PT1M}", initialDelayString = "PT5S")
  public void recovery() {
    run("recovery", 7002, () -> {
      int n = 0;
      for (Store.Open open : store.openAttempts(settings.lockTtl.compareTo(settings.callDeadline) < 0 ? settings.lockTtl : settings.callDeadline.plusSeconds(5))) {
        if (recover(open)) {
          n++;
        }
      }
      return n;
    });
  }

  boolean recover(Store.Open open) {
    Ctx ctx = new Ctx(MDC.get("correlationId"), null, Instant.now(), "recovery");
    ParticipantStatus status;
    try {
      status = idp.readStatus(open.participantId().toString(), ctx, Instant.now().plusSeconds(12));
    } catch (RuntimeException e) {
      LOG.info("recovery of {} postponed: status cannot be read", open.id());
      return false;
    }
    Instant now = clock.now();
    if (status == ParticipantStatus.ACTIVE) {
      store.writeVoid(open.id(), open.participantId(), now, null);
      return true;
    }
    boolean done = status == ParticipantStatus.OFFBOARDED;
    String result = done ? (open.forced() ? "FORCED" : "COMPLETED") : "INTERRUPTED";
    String subject = null;
    String body = null;
    if (done && open.recipient() != null) {
      EmailRenderer.Email mail = renderer.render(open.organization(), open.participantId().toString(),
          open.id().toString(), now);
      subject = mail.subject();
      body = mail.message();
    }
    store.recoverEnd(new Store.End(open.id(), open.participantId(), now, result, status.name(), 0, 0, List.of(), 0,
        true, null), subject, body);
    LOG.info("attempt {} closed by the recovery job with result {}", open.id(), result);
    return true;
  }

  @Scheduled(fixedDelayString = "${OFFBOARDING_OUTBOX_RELAY_INTERVAL:PT5S}", initialDelayString = "PT3S")
  public void relay() {
    run("relay", 7003, () -> {
      int sent = 0;
      for (Store.Mail m : store.claimQueued(20)) {
        if (!publish(m)) {
          break;
        }
        store.markSent(m.id());
        sent++;
      }
      return sent;
    });
  }

  private boolean publish(Store.Mail m) {
    var payload = Json.object();
    payload.put("channel", "email");
    payload.put("to", m.recipient());
    payload.put("subject", m.subject());
    payload.put("message", m.body());
    ProducerRecord<String, String> rec = new ProducerRecord<>(settings.kafkaTopic, m.participantId().toString(),
        Json.write(payload));
    rec.headers().add("eventId", m.eventId().toString().getBytes(StandardCharsets.UTF_8));
    if (m.correlationId() != null) {
      rec.headers().add("correlationId", m.correlationId().getBytes(StandardCharsets.UTF_8));
    }
    if (m.traceparent() != null) {
      rec.headers().add("traceparent", m.traceparent().getBytes(StandardCharsets.UTF_8));
    }
    try {
      producer().send(rec).get(8, TimeUnit.SECONDS);
      LOG.info("e-mail notice of attempt {} handed to Kafka", m.attemptId());
      return true;
    } catch (Exception e) {
      LOG.warn("e-mail notice of attempt {} not published yet: {}", m.attemptId(), e.getMessage());
      return false;
    }
  }

  private synchronized KafkaProducer<String, String> producer() {
    if (producer == null) {
      Properties p = new Properties();
      p.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, settings.kafkaBootstrap);
      p.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());
      p.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());
      p.put(ProducerConfig.ACKS_CONFIG, "all");
      p.put(ProducerConfig.MAX_BLOCK_MS_CONFIG, 5000);
      p.put(ProducerConfig.REQUEST_TIMEOUT_MS_CONFIG, 5000);
      p.put(ProducerConfig.DELIVERY_TIMEOUT_MS_CONFIG, 7000);
      p.put(ProducerConfig.LINGER_MS_CONFIG, 0);
      p.put(ProducerConfig.RECONNECT_BACKOFF_MAX_MS_CONFIG, 2000);
      producer = new KafkaProducer<>(p);
    }
    return producer;
  }

  @Scheduled(fixedDelayString = "${OFFBOARDING_RETENTION_JOB_INTERVAL:PT1H}", initialDelayString = "PT30S")
  public void retention() {
    run("retention", 7004, () -> {
      if (settings.retentionPassword.isBlank()) {
        return 0;
      }
      Instant cutoff = clock.now().atOffset(ZoneOffset.UTC).minus(settings.auditRetention).toInstant();
      JdbcTemplate jdbc = new JdbcTemplate(new DriverManagerDataSource(settings.jdbcUrl, settings.retentionUser,
          settings.retentionPassword));
      Integer n = jdbc.queryForObject("SELECT purge_attempts(?)", Integer.class, Timestamp.from(cutoff));
      LOG.info("audit retention removed {} attempt entries older than {}", n, cutoff);
      return n == null ? 0 : n;
    });
  }

  @PreDestroy
  synchronized void close() {
    if (producer != null) {
      producer.close(java.time.Duration.ofSeconds(3));
    }
  }
}
