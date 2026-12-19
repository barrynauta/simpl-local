package eu.simpl.contract.manager.jobs;

import eu.simpl.contract.common.outbound.DependencyException;
import eu.simpl.contract.common.text.Times;
import eu.simpl.contract.common.web.Correlation;
import eu.simpl.contract.manager.config.Settings;
import eu.simpl.contract.manager.neighbour.Neighbours;
import eu.simpl.contract.manager.service.Metrics;
import eu.simpl.contract.manager.service.Outbox;
import eu.simpl.contract.manager.service.SigningService;
import eu.simpl.contract.manager.service.ValidationService;
import eu.simpl.contract.manager.store.TaskStore;
import eu.simpl.contract.manager.store.TaskStore.Task;
import jakarta.annotation.PreDestroy;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.Semaphore;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Runs the work recorded after commits on a bounded pool (Q3). Every instance may run it: tasks are claimed with
 * SKIP LOCKED and a 60 s lease, so a killed instance never blocks the others for long. Failed tasks are retried after
 * 1 s, 2 s and 4 s and go to the back of the queue.
 */
@Component
public class TaskWorker {
    private static final Logger LOG = LoggerFactory.getLogger(TaskWorker.class);
    static final Duration LEASE = Duration.ofSeconds(60);
    private final TaskStore tasks;
    private final Neighbours neighbours;
    private final ValidationService validation;
    private final SigningService signing;
    private final EmailPublisher email;
    private final Settings settings;
    private final ObjectMapper mapper;
    private final Metrics metrics;
    private final int threads;
    private final java.time.Duration breakerOpen;
    private final Semaphore slots;
    private final ThreadPoolExecutor pool;

    public TaskWorker(
            TaskStore tasks,
            Neighbours neighbours,
            ValidationService validation,
            SigningService signing,
            EmailPublisher email,
            Settings settings,
            ObjectMapper mapper,
            Metrics metrics,
            @Value("${app.worker-threads:8}") int threads,
            @Value("${app.http.breaker-open}") java.time.Duration breakerOpen) {
        this.breakerOpen = breakerOpen;
        this.tasks = tasks;
        this.neighbours = neighbours;
        this.validation = validation;
        this.signing = signing;
        this.email = email;
        this.settings = settings;
        this.mapper = mapper;
        this.metrics = metrics;
        this.threads = threads;
        this.slots = new Semaphore(threads);
        this.pool = new ThreadPoolExecutor(threads, threads, 60, TimeUnit.SECONDS, new ArrayBlockingQueue<>(threads));
    }

    @Scheduled(fixedDelayString = "${app.worker-poll:PT0.25S}")
    public void poll() {
        int free = slots.availablePermits();
        if (free == 0 || pool.isShutdown()) {
            return;
        }
        List<Task> claimed;
        try {
            claimed = tasks.claim(free, Times.now(), LEASE);
        } catch (RuntimeException e) {
            LOG.atWarn().log("task store unavailable; will try again");
            return;
        }
        for (Task t : claimed) {
            slots.acquireUninterruptibly();
            pool.execute(() -> {
                try {
                    handle(t);
                } finally {
                    slots.release();
                }
            });
        }
    }

    void handle(Task t) {
        Correlation.set(t.correlationId() == null ? Correlation.current() : t.correlationId(), t.traceId());
        try {
            run(t);
            tasks.done(t.id());
        } catch (RuntimeException e) {
            failed(t, e);
        } finally {
            Correlation.clear();
        }
    }

    void run(Task t) {
        switch (t.kind()) {
            case Outbox.NOTIFY -> {
                String type = type(t.payload());
                try {
                    neighbours.notifyConnector(t.contractNegotiationId(), t.payload());
                    metrics.notification(type, "sent").increment();
                } catch (RuntimeException e) {
                    if (t.attempts() >= t.maxAttempts()) {
                        metrics.notification(type, "failed").increment();
                    }
                    throw e;
                }
            }
            case Outbox.VALIDATE -> validation.run(t.contractNegotiationId());
            case Outbox.SIGN -> signing.sign(t.contractNegotiationId());
            case Outbox.EMAIL -> email.publish(t.contractNegotiationId(), t.payload());
            default -> LOG.atError().addKeyValue("kind", t.kind()).log("unknown task kind");
        }
    }

    private void failed(Task t, RuntimeException e) {
        boolean conflict = e instanceof eu.simpl.contract.common.web.ApiException;
        try {
            if (e instanceof DependencyException d && d.kind() == DependencyException.Kind.CIRCUIT_OPEN) {
                // D32: a call the open breaker stopped never reached the neighbour, so it is no try.
                tasks.deferAt(t.id(), Times.now().plus(breakerOpen));
                LOG.atWarn()
                        .addKeyValue("contractNegotiationId", t.contractNegotiationId())
                        .addKeyValue("task", t.kind())
                        .log("circuit open; task deferred without using an attempt");
                return;
            }
            if (!conflict && t.attempts() < t.maxAttempts()) {
                long delay = settings.retryBase.toMillis() * (1L << (t.attempts() - 1));
                tasks.retryAt(t.id(), Times.now().plusMillis(delay));
                LOG.atWarn()
                        .addKeyValue("contractNegotiationId", t.contractNegotiationId())
                        .addKeyValue("task", t.kind())
                        .addKeyValue("attempt", t.attempts())
                        .log("task failed; retry planned");
            } else {
                tasks.giveUp(t.id());
                LOG.atError()
                        .addKeyValue("contractNegotiationId", t.contractNegotiationId())
                        .addKeyValue("task", t.kind())
                        .addKeyValue("attempts", t.attempts())
                        .addKeyValue(
                                "failure",
                                e instanceof DependencyException d
                                        ? d.neighbour() + " " + d.kind()
                                        : e.getClass().getSimpleName())
                        .log("task failed for good");
            }
        } catch (RuntimeException store) {
            LOG.atError().addKeyValue("task", t.kind()).log("could not record the task failure; the lease will end");
        }
    }

    private String type(String payload) {
        try {
            JsonNode n = mapper.readTree(payload);
            return n.get("type").stringValue();
        } catch (RuntimeException e) {
            return "UNKNOWN";
        }
    }

    public int threads() {
        return threads;
    }

    @PreDestroy
    public void stop() throws InterruptedException {
        pool.shutdown();
        pool.awaitTermination(20, TimeUnit.SECONDS);
    }
}
