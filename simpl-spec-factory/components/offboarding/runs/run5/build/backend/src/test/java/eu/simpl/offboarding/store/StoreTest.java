package eu.simpl.offboarding.store;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import eu.simpl.offboarding.support.Json;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@Testcontainers
class StoreTest {
  @Container
  static final PostgreSQLContainer PG = new PostgreSQLContainer("postgres:16-alpine");

  static Store store;
  static JdbcTemplate appJdbc;
  static DriverManagerDataSource owner;
  static DriverManagerDataSource retention;

  @BeforeAll
  static void setUp() throws SQLException {
    try (Connection c = DriverManager.getConnection(PG.getJdbcUrl(), PG.getUsername(), PG.getPassword());
        Statement s = c.createStatement()) {
      s.execute("CREATE ROLE offboarding_owner LOGIN CREATEDB PASSWORD 'o'");
      s.execute("CREATE ROLE offboarding LOGIN PASSWORD 'a'");
      s.execute("CREATE ROLE offboarding_retention LOGIN PASSWORD 'r'");
      s.execute("ALTER SCHEMA public OWNER TO offboarding_owner");
      s.execute("GRANT USAGE ON SCHEMA public TO offboarding, offboarding_retention");
    }
    Flyway.configure().dataSource(PG.getJdbcUrl(), "offboarding_owner", "o").load().migrate();
    DriverManagerDataSource app = new DriverManagerDataSource(PG.getJdbcUrl(), "offboarding", "a");
    owner = new DriverManagerDataSource(PG.getJdbcUrl(), "offboarding_owner", "o");
    retention = new DriverManagerDataSource(PG.getJdbcUrl(), "offboarding_retention", "r");
    appJdbc = new JdbcTemplate(app);
    store = new Store(appJdbc, new TransactionTemplate(new DataSourceTransactionManager(app)));
  }

  private static Store.Start start(UUID id, UUID pid, String checks, String forced) {
    return new Store.Start(id, pid, "op", Instant.now().truncatedTo(ChronoUnit.MILLIS), "a reason of some length",
        checks, forced, null, "corr");
  }

  private static Store.End end(UUID id, UUID pid, String result) {
    return new Store.End(id, pid, Instant.now().truncatedTo(ChronoUnit.MILLIS), result, "OFFBOARDED", 2, 0,
        List.of("u1", "u2"), 0, false, null);
  }

  private static final String PASSED = "[{\"check\":\"ACTIVE_CONTRACTS\",\"outcome\":\"PASSED\"}]";
  private static final String NOT_POSSIBLE = "[{\"check\":\"ACTIVE_CONTRACTS\",\"outcome\":\"NOT_POSSIBLE\"}]";

  @Test
  void pingAndLock() {
    assertThat(store.ping()).isTrue();
    UUID pid = UUID.randomUUID();
    UUID a = UUID.randomUUID();
    UUID b = UUID.randomUUID();
    assertThat(store.locked(pid)).isFalse();
    assertThat(store.tryLock(pid, a, Duration.ofSeconds(60))).isTrue();
    assertThat(store.locked(pid)).isTrue();
    assertThat(store.tryLock(pid, b, Duration.ofSeconds(60))).isFalse();
    store.unlock(pid, b);
    assertThat(store.locked(pid)).isTrue();
    store.unlock(pid, a);
    assertThat(store.locked(pid)).isFalse();
    assertThat(store.tryLock(pid, a, Duration.ofMillis(1))).isTrue();
    sleep(50);
    assertThat(store.tryLock(pid, b, Duration.ofSeconds(60))).isTrue();
  }

  @Test
  void completedAttemptWithOutboxRelease() {
    UUID pid = UUID.randomUUID();
    UUID id = UUID.randomUUID();
    store.writeStart(start(id, pid, PASSED, null), new Store.Held("a@b.eu", "Acme", "tp"), UUID.randomUUID(), null);
    assertThat(store.find(pid, id)).isEmpty();
    assertThat(store.hasProof(pid)).isTrue();
    assertThat(store.writeEnd(end(id, pid, "COMPLETED"), "subj", "body")).isTrue();
    AttemptRow row = store.find(pid, id).orElseThrow();
    assertThat(row.result()).isEqualTo("COMPLETED");
    assertThat(row.disabledUserIds()).containsExactly("u1", "u2");
    assertThat(row.outboxState()).isEqualTo(Store.QUEUED);
    assertThat(row.forcedRequest()).isNull();
    assertThat(store.latest(pid)).isPresent();
    assertThat(store.find(UUID.randomUUID(), id)).isEmpty();

    List<Store.Mail> mails = appJdbc.getDataSource() == null ? List.of() : store.inTx(() -> store.claimQueued(50));
    assertThat(mails).extracting(Store.Mail::attemptId).contains(id);
    Store.Mail m = mails.stream().filter(x -> x.attemptId().equals(id)).findFirst().orElseThrow();
    assertThat(m.recipient()).isEqualTo("a@b.eu");
    assertThat(m.subject()).isEqualTo("subj");
    store.markSent(m.id());
    assertThat(store.find(pid, id).orElseThrow().outboxState()).isEqualTo(Store.SENT);
    assertThat(appJdbc.queryForObject("SELECT recipient FROM outbox WHERE id = ?", String.class, m.id())).isNull();
  }

  @Test
  void secondCompletionIsRefusedAndRecoveredAsInterrupted() {
    UUID pid = UUID.randomUUID();
    UUID one = UUID.randomUUID();
    UUID two = UUID.randomUUID();
    store.writeStart(start(one, pid, PASSED, null), null, UUID.randomUUID(), null);
    store.writeStart(start(two, pid, PASSED, null), null, UUID.randomUUID(), null);
    assertThat(store.writeEnd(end(one, pid, "FORCED"), null, null)).isTrue();
    assertThat(store.writeEnd(end(two, pid, "COMPLETED"), null, null)).isFalse();
    store.recoverEnd(end(two, pid, "COMPLETED"), null, null);
    AttemptRow r = store.find(pid, two).orElseThrow();
    assertThat(r.result()).isEqualTo("INTERRUPTED");
    assertThat(r.interruptionReason()).isEqualTo("ANOTHER_ATTEMPT_COMPLETED");
    assertThat(r.recovered()).isTrue();
    assertThat(store.latest(pid).orElseThrow().id()).isEqualTo(two);
  }

  @Test
  void stoppedVoidAndOpenAttempts() {
    UUID pid = UUID.randomUUID();
    UUID stopped = UUID.randomUUID();
    Runnable[] extra = {() -> appJdbc.queryForObject("SELECT 1", Integer.class)};
    store.writeStopped(start(stopped, pid, NOT_POSSIBLE, null), end(stopped, pid, "STOPPED"), extra[0]);
    assertThat(store.find(pid, stopped).orElseThrow().result()).isEqualTo("STOPPED");
    assertThat(store.hasProof(pid)).isFalse();

    UUID v = UUID.randomUUID();
    store.writeStart(start(v, pid, PASSED, null), new Store.Held("a@b.eu", "Acme", null), UUID.randomUUID(), extra[0]);
    store.writeVoid(v, pid, Instant.now(), extra[0]);
    assertThat(store.find(pid, v)).isEmpty();
    assertThat(appJdbc.queryForObject("SELECT state FROM outbox WHERE attempt_id = ?", String.class, v))
        .isEqualTo(Store.DROPPED);

    UUID open = UUID.randomUUID();
    store.writeStart(start(open, pid, PASSED, null), new Store.Held("x@y.eu", "Org", null), UUID.randomUUID(), null);
    sleep(30);
    List<Store.Open> opens = store.openAttempts(Duration.ofMillis(1));
    assertThat(opens).extracting(Store.Open::id).contains(open);
    assertThat(store.openAttempts(Duration.ofHours(1))).extracting(Store.Open::id).doesNotContain(open);
    // an interrupted end drops the outbox
    assertThat(store.writeEnd(end(open, pid, "INTERRUPTED"), null, null)).isTrue();
    assertThat(appJdbc.queryForObject("SELECT state FROM outbox WHERE attempt_id = ?", String.class, open))
        .isEqualTo(Store.DROPPED);
  }

  @Test
  void forcedProofCountsEvenWithFailedChecks() {
    UUID pid = UUID.randomUUID();
    UUID id = UUID.randomUUID();
    store.writeStart(start(id, pid, NOT_POSSIBLE, "{\"id\":\"x\"}"), null, UUID.randomUUID(), null);
    assertThat(store.hasProof(pid)).isTrue();
    assertThat(store.writeEnd(end(id, pid, "FORCED"), null, null)).isTrue();
    assertThat(Json.parse(appJdbc.queryForObject("SELECT forced_request::text FROM attempt_start WHERE id = ?",
        String.class, id)).get("id").asString()).isEqualTo("x");
    assertThat(store.find(pid, id).orElseThrow().forcedRequest()).isNotNull();
  }

  @Test
  void forcedRequestLifecycle() {
    UUID pid = UUID.randomUUID();
    UUID basedOn = UUID.randomUUID();
    Instant now = Instant.now().truncatedTo(ChronoUnit.MILLIS);
    Store.Forced f1 = new Store.Forced(UUID.randomUUID(), pid, "PENDING", "reason one reason one", basedOn, "alice",
        now, now.plusSeconds(3600), null, null, null);
    assertThat(store.insertForced(f1, now)).isTrue();
    Store.Forced f2 = new Store.Forced(UUID.randomUUID(), pid, "PENDING", "reason two reason two", basedOn, "alice",
        now, now.plusSeconds(3600), null, null, null);
    assertThat(store.insertForced(f2, now)).isFalse();
    assertThat(store.forcedOf(pid)).hasSize(1);
    assertThat(store.forced(pid, f1.id()).orElseThrow().state()).isEqualTo("PENDING");
    assertThat(store.forced(UUID.randomUUID(), f1.id())).isEmpty();

    UUID oid = UUID.randomUUID();
    assertThat(store.transition(f1.id(), "CONFIRMED", "bob", oid, now)).isTrue();
    assertThat(store.transition(f1.id(), "CONFIRMED", "bob", oid, now)).isFalse();
    Store.Forced c = store.forced(pid, f1.id()).orElseThrow();
    assertThat(c.state()).isEqualTo("CONFIRMED");
    assertThat(c.confirmedBy()).isEqualTo("bob");
    store.reopen(f1.id());
    assertThat(store.forced(pid, f1.id()).orElseThrow().state()).isEqualTo("PENDING");
    assertThat(store.transition(f1.id(), "CANCELLED", "carol", null, now)).isTrue();
    assertThat(store.forced(pid, f1.id()).orElseThrow().cancelledBy()).isEqualTo("carol");

    // a lapsed pending request is expired by a new insert, and by expireDue
    Store.Forced old = new Store.Forced(UUID.randomUUID(), pid, "PENDING", "reason old reason old", basedOn, "a",
        now.minusSeconds(100), now.minusSeconds(50), null, null, null);
    assertThat(store.insertForced(old, now.minusSeconds(100))).isTrue();
    assertThat(store.transition(old.id(), "CONFIRMED", "b", oid, now)).isFalse();
    assertThat(store.expireDue(now)).isEqualTo(1);
    assertThat(store.forced(pid, old.id()).orElseThrow().state()).isEqualTo("EXPIRED");
    Store.Forced old2 = new Store.Forced(UUID.randomUUID(), pid, "PENDING", "reason old reason old", basedOn, "a",
        now.minusSeconds(100), now.minusSeconds(50), null, null, null);
    assertThat(store.insertForced(old2, now.minusSeconds(100))).isTrue();
    Store.Forced fresh = new Store.Forced(UUID.randomUUID(), pid, "PENDING", "reason new reason new", basedOn, "a",
        now, now.plusSeconds(100), null, null, null);
    assertThat(store.insertForced(fresh, now)).isTrue();
    assertThat(store.forced(pid, old2.id()).orElseThrow().state()).isEqualTo("EXPIRED");
  }

  @Test
  void jobLockIsExclusive() {
    AtomicBoolean ran = new AtomicBoolean();
    assertThat(store.underJobLock(4711L, () -> ran.set(true))).isTrue();
    assertThat(ran).isTrue();
    java.util.concurrent.atomic.AtomicReference<Boolean> inner = new java.util.concurrent.atomic.AtomicReference<>();
    store.underJobLock(4712L, () -> {
      Thread t = new Thread(() -> inner.set(new Store(appJdbc,
          new TransactionTemplate(new DataSourceTransactionManager(appJdbc.getDataSource())))
          .underJobLock(4712L, () -> { })));
      t.start();
      try {
        t.join();
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
      }
    });
    assertThat(inner.get()).isFalse();
  }

  @Test
  void grantsAndRetention() throws SQLException {
    UUID pid = UUID.randomUUID();
    UUID id = UUID.randomUUID();
    store.writeStopped(start(id, pid, NOT_POSSIBLE, null), end(id, pid, "STOPPED"), null);
    // the application role can never update or delete audit entries
    assertThatThrownBy(() -> appJdbc.update("DELETE FROM attempt_end WHERE attempt_id = ?", id))
        .rootCause().hasMessageContaining("permission denied");
    assertThatThrownBy(() -> appJdbc.update("UPDATE attempt_start SET reason = 'x' WHERE id = ?", id))
        .rootCause().hasMessageContaining("permission denied");
    // the retention role can only run the purge function
    JdbcTemplate ret = new JdbcTemplate(retention);
    assertThatThrownBy(() -> ret.queryForList("SELECT * FROM attempt_start")).rootCause().hasMessageContaining("permission denied");
    Integer purged = ret.queryForObject("SELECT purge_attempts(?)", Integer.class,
        java.sql.Timestamp.from(Instant.now().plusSeconds(60)));
    assertThat(purged).isGreaterThanOrEqualTo(1);
    assertThat(new JdbcTemplate(owner).queryForObject("SELECT count(*) FROM attempt_end WHERE attempt_id = ?",
        Integer.class, id)).isZero();
  }

  @Test
  void unavailableStoreIsReportedAsSuch() {
    DriverManagerDataSource dead = new DriverManagerDataSource("jdbc:postgresql://127.0.0.1:1/none", "x", "y");
    Store broken = new Store(new JdbcTemplate(dead), new TransactionTemplate(new DataSourceTransactionManager(dead)));
    assertThat(broken.ping()).isFalse();
    assertThatThrownBy(() -> broken.locked(UUID.randomUUID())).isInstanceOf(StoreUnavailable.class);
    assertThatThrownBy(() -> broken.inTx(() -> 1)).isInstanceOf(StoreUnavailable.class);
    broken.unlock(UUID.randomUUID(), UUID.randomUUID());
  }

  private static void sleep(long ms) {
    try {
      Thread.sleep(ms);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
    }
  }
}
