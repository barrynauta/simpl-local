package eu.simpl.contract.manager.service;

import eu.simpl.contract.common.client.CallKind;
import eu.simpl.contract.common.client.NeighbourException;
import eu.simpl.contract.common.client.NeighbourResponse;
import eu.simpl.contract.manager.config.ManagerSettings;
import eu.simpl.contract.manager.domain.TaskType;
import eu.simpl.contract.manager.store.Task;
import eu.simpl.contract.manager.store.TaskStore;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.http.HttpMethod;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

/**
 * Works through the task outbox (D13, D32, D41, D64). Each round claims due tasks oldest due first
 * until none is due, so every task gets its turn; a failing task is moved behind the others. Retries
 * after 1 s, 2 s and 4 s; a try refused by an open breaker does not count; all tries end within the
 * establishment timeout, then an ERROR line is logged.
 */
@Component
public class TaskWorker {

    static final int PAGE = 20;
    static final int MAX_RETRIES = 3;
    static final int MAX_ERRORS = 10;
    private static final Logger LOG = LoggerFactory.getLogger(TaskWorker.class);

    private final TaskStore tasks;
    private final VerificationService verification;
    private final ProviderSigningService signing;
    private final EmailNotifier email;
    private final Neighbours neighbours;
    private final Json json;
    private final Clock clock;
    private final ManagerSettings settings;
    private final ManagerMetrics metrics;
    private final ExecutorService pool = Executors.newFixedThreadPool(8);
    private Instant lastStoreWarning = Instant.EPOCH;

    public TaskWorker(
            TaskStore tasks,
            VerificationService verification,
            ProviderSigningService signing,
            EmailNotifier email,
            Neighbours neighbours,
            Json json,
            Clock clock,
            ManagerSettings settings,
            ManagerMetrics metrics) {
        this.tasks = tasks;
        this.verification = verification;
        this.signing = signing;
        this.email = email;
        this.neighbours = neighbours;
        this.json = json;
        this.clock = clock;
        this.settings = settings;
        this.metrics = metrics;
    }

    /** Outcome of one task try. */
    enum Outcome {
        DONE,
        FAILED,
        BLOCKED
    }

    @Scheduled(fixedDelayString = "${TASK_POLL_MS:300}")
    public void poll() {
        try {
            int rounds = 0;
            List<Task> claimed;
            do {
                claimed = tasks.claimDue(clock.instant(), PAGE, Duration.ofSeconds(60));
                runAll(claimed);
                rounds++;
            } while (claimed.size() == PAGE && rounds < 50);
        } catch (RuntimeException e) {
            warnStore(e);
        }
    }

    private void runAll(List<Task> claimed) {
        List<Future<?>> running = new ArrayList<>();
        for (Task task : claimed) {
            running.add(pool.submit(() -> runOne(task)));
        }
        for (Future<?> future : running) {
            try {
                future.get();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            } catch (java.util.concurrent.ExecutionException e) {
                LOG.atError().setCause(e.getCause()).log("task failed unexpectedly");
            }
        }
    }

    void runOne(Task task) {
        if (task.correlationId() != null) {
            MDC.put("correlationId", task.correlationId());
        }
        try {
            Outcome outcome = execute(task);
            settle(task, outcome);
        } catch (RuntimeException e) {
            failedUnexpectedly(task, e);
        } finally {
            MDC.remove("correlationId");
        }
    }

    /** An unexpected error (for example the store): tried again with back-off, at most MAX_ERRORS times. */
    void failedUnexpectedly(Task task, RuntimeException e) {
        int attempts = task.attempts() + 1;
        if (attempts > MAX_ERRORS) {
            LOG.atError()
                    .addKeyValue("contractNegotiationId", task.contractNegotiationId())
                    .addKeyValue("taskType", task.type().name())
                    .setCause(e)
                    .log("follow-up step abandoned after repeated errors");
            tasks.delete(task.id());
            return;
        }
        LOG.atWarn()
                .addKeyValue("contractNegotiationId", task.contractNegotiationId())
                .addKeyValue("taskType", task.type().name())
                .addKeyValue("error", e.getClass().getSimpleName())
                .log("task could not run; it will be tried again");
        tasks.reschedule(task.id(), attempts, clock.instant().plusSeconds(Math.min(30L, 1L << Math.min(attempts, 5))));
    }

    Outcome execute(Task task) {
        return switch (task.type()) {
            case VALIDATION -> {
                verification.run(task.contractNegotiationId());
                yield Outcome.DONE;
            }
            case EMAIL -> {
                email.send(task.contractNegotiationId());
                yield Outcome.DONE;
            }
            case PROVIDER_SIGNING -> signingOutcome(task);
            case NOTIFICATION -> notify(task);
        };
    }

    private Outcome signingOutcome(Task task) {
        if (signing.signingBreakersOpen()) {
            return Outcome.BLOCKED;
        }
        return signing.signAutomatically(task.contractNegotiationId()) == ProviderSigningService.Result.FAILED
                ? Outcome.FAILED
                : Outcome.DONE;
    }

    private Outcome notify(Task task) {
        JsonNode body = json.read(task.payload());
        String type = body == null ? "UNKNOWN" : body.path("type").asString("UNKNOWN");
        try {
            NeighbourResponse response = neighbours
                    .connector()
                    .call(
                            CallKind.BACKGROUND,
                            HttpMethod.POST,
                            "/notifications/{id}",
                            task.payload(),
                            task.contractNegotiationId());
            if (response.is2xx()) {
                metrics.notification(type, "delivered");
                return Outcome.DONE;
            }
            return Outcome.FAILED;
        } catch (NeighbourException e) {
            return e.reason() == NeighbourException.Reason.BREAKER_OPEN ? Outcome.BLOCKED : Outcome.FAILED;
        }
    }

    void settle(Task task, Outcome outcome) {
        Instant now = clock.instant();
        boolean expired = task.createdAt().plus(settings.establishmentTimeout()).isBefore(now);
        if (outcome == Outcome.DONE) {
            tasks.delete(task.id());
        } else if (outcome == Outcome.BLOCKED && !expired) {
            tasks.reschedule(task.id(), task.attempts(), now.plusSeconds(1));
        } else if (outcome == Outcome.FAILED && task.attempts() < MAX_RETRIES && !expired) {
            int attempts = task.attempts() + 1;
            metrics.notification(typeOf(task), "retried");
            tasks.reschedule(task.id(), attempts, now.plusSeconds(1L << (attempts - 1)));
        } else {
            tasks.delete(task.id());
            metrics.notification(typeOf(task), "abandoned");
            LOG.atError()
                    .addKeyValue("contractNegotiationId", task.contractNegotiationId())
                    .addKeyValue("taskType", task.type().name())
                    .addKeyValue("attempts", task.attempts() + 1)
                    .log("follow-up step abandoned after its retries");
        }
    }

    private String typeOf(Task task) {
        if (task.type() != TaskType.NOTIFICATION) {
            return task.type().name();
        }
        JsonNode body = json.read(task.payload());
        return body == null ? "UNKNOWN" : body.path("type").asString("UNKNOWN");
    }

    private void warnStore(RuntimeException e) {
        Instant now = clock.instant();
        if (lastStoreWarning.plusSeconds(60).isBefore(now)) {
            lastStoreWarning = now;
            LOG.atWarn().setCause(e).log("task outbox not reachable; background work waits for the store");
        }
    }

    public void shutdown() {
        pool.shutdown();
    }
}
