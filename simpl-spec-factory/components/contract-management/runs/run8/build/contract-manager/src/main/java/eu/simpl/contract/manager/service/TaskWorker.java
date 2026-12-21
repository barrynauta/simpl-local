package eu.simpl.contract.manager.service;

import eu.simpl.contract.common.CorrelationIdFilter;
import eu.simpl.contract.common.Neighbour;
import eu.simpl.contract.common.NeighbourFailure;
import eu.simpl.contract.common.NeighbourResponse;
import eu.simpl.contract.manager.config.ManagerProperties;
import eu.simpl.contract.manager.config.Neighbours;
import eu.simpl.contract.manager.store.BackgroundTask;
import eu.simpl.contract.manager.store.TaskRepository;
import io.micrometer.core.instrument.MeterRegistry;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.http.HttpMethod;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Runs the background tasks: connector notifications with 3 retries after 1 s, 2 s and 4 s (D13, D32), the
 * asynchronous validation (D16), Provider signing retries (D41) and the email (D20). Each poll claims the oldest due
 * tasks and leases them, so a task that keeps failing goes to the back and never blocks the others.
 */
@Component
public class TaskWorker {

    static final long[] RETRY_DELAYS = {1, 2, 4};
    private static final Logger LOG = LoggerFactory.getLogger(TaskWorker.class);

    private final TaskRepository tasks;
    private final Neighbours neighbours;
    private final ValidationService validation;
    private final ProviderSigningService signing;
    private final EmailNotifier email;
    private final ExecutorService executor;
    private final ManagerProperties properties;
    private final JsonMapper mapper;
    private final Clock clock;
    private final MeterRegistry meters;
    private final TraceContexts traces;

    public TaskWorker(
            TaskRepository tasks,
            Neighbours neighbours,
            ValidationService validation,
            ProviderSigningService signing,
            EmailNotifier email,
            ExecutorService taskExecutor,
            ManagerProperties properties,
            JsonMapper mapper,
            Clock clock,
            MeterRegistry meters,
            TraceContexts traces) {
        this.tasks = tasks;
        this.neighbours = neighbours;
        this.validation = validation;
        this.signing = signing;
        this.email = email;
        this.executor = taskExecutor;
        this.properties = properties;
        this.mapper = mapper;
        this.clock = clock;
        this.meters = meters;
        this.traces = traces;
        for (ConnectorNotification type : ConnectorNotification.values()) {
            for (String outcome : List.of("sent", "failed")) {
                meters.counter("contract_connector_notifications", "type", type.name(), "outcome", outcome);
            }
        }
    }

    private volatile java.time.Instant lastStoreError;

    /** Claims due tasks and hands them to the bounded worker pool. */
    @Scheduled(fixedDelayString = "${contract.tasks.poll-interval:PT0.25S}")
    public void poll() {
        List<BackgroundTask> due;
        try {
            due = tasks.claimDue(
                    properties.tasks().batch(),
                    clock.instant(),
                    properties.tasks().lease());
        } catch (RuntimeException e) {
            java.time.Instant now = clock.instant();
            if (lastStoreError == null || now.isAfter(lastStoreError.plusSeconds(30))) {
                lastStoreError = now;
                LOG.atError()
                        .addKeyValue("error_class", e.getClass().getName())
                        .log(
                                "Background tasks cannot be read; the store is unavailable (repeats are suppressed for 30 s)");
            }
            return;
        }
        lastStoreError = null;
        for (BackgroundTask task : due) {
            executor.execute(() -> runWithContext(task));
        }
    }

    void runWithContext(BackgroundTask task) {
        if (task.correlationId() != null) {
            MDC.put(CorrelationIdFilter.MDC_KEY, task.correlationId());
        }
        MDC.put("contractNegotiationId", task.contractNegotiationId());
        try (TraceContexts.Scope ignored = traces.continueTrace(task.traceParent())) {
            run(task);
        } catch (RuntimeException e) {
            LOG.atError().setCause(e).addKeyValue("task", task.kind()).log("Background task failed; it is tried again");
        } finally {
            MDC.clear();
        }
    }

    void run(BackgroundTask task) {
        switch (task.kind()) {
            case NOTIFY -> notifyConnector(task);
            case VALIDATE -> {
                validation.validate(task.contractNegotiationId());
                tasks.done(task.id());
            }
            case PROVIDER_SIGNING -> retrySigning(task);
            case EMAIL -> {
                email.send(task.contractNegotiationId(), task.payload(), task.correlationId());
                tasks.done(task.id());
            }
        }
    }

    private void notifyConnector(BackgroundTask task) {
        JsonNode message = mapper.readTree(task.payload());
        String type = message.get("type").asString();
        try {
            NeighbourResponse response = neighbours
                    .connector()
                    .call(
                            Neighbour.Mode.BACKGROUND,
                            HttpMethod.POST,
                            "/notifications/" + task.contractNegotiationId(),
                            task.payload().getBytes(StandardCharsets.UTF_8),
                            Map.of());
            if (response.ok()) {
                tasks.done(task.id());
                meters.counter("contract_connector_notifications", "type", type, "outcome", "sent")
                        .increment();
                return;
            }
            countAttempt(task, type, "answer " + response.status());
        } catch (NeighbourFailure e) {
            if (e.kind() == NeighbourFailure.Kind.OPEN) {
                waitForBreaker(task, type);
                return;
            }
            countAttempt(task, type, e.kind().name());
        }
    }

    private void retrySigning(BackgroundTask task) {
        int attempt = task.attempts() + 1;
        if (signing.signAutomatically(task.contractNegotiationId(), attempt)) {
            tasks.done(task.id());
            return;
        }
        if (breakerOpen()) {
            if (pastDeadline(task)) {
                giveUp(task, "Provider signing", "PROVIDER_SIGNING");
            } else {
                tasks.retryAt(task.id(), task.attempts(), clock.instant().plusSeconds(1));
            }
            return;
        }
        if (attempt >= ProviderSigningService.RETRIES || pastDeadline(task)) {
            giveUp(task, "Provider signing", "PROVIDER_SIGNING");
        } else {
            tasks.retryAt(task.id(), attempt, clock.instant().plusSeconds(RETRY_DELAYS[attempt]));
        }
    }

    private boolean breakerOpen() {
        return neighbours
                        .vcIssuer()
                        .breaker(Neighbour.Mode.BACKGROUND)
                        .getState()
                        .name()
                        .equals("OPEN")
                || neighbours
                        .signer()
                        .breaker(Neighbour.Mode.BACKGROUND)
                        .getState()
                        .name()
                        .equals("OPEN")
                || neighbours
                        .wallet()
                        .breaker(Neighbour.Mode.BACKGROUND)
                        .getState()
                        .name()
                        .equals("OPEN");
    }

    private void countAttempt(BackgroundTask task, String type, String failure) {
        int attempts = task.attempts() + 1;
        if (attempts > RETRY_DELAYS.length || pastDeadline(task)) {
            meters.counter("contract_connector_notifications", "type", type, "outcome", "failed")
                    .increment();
            giveUp(task, "Connector notification " + type + " (" + failure + ")", type);
            return;
        }
        tasks.retryAt(task.id(), attempts, clock.instant().plusSeconds(RETRY_DELAYS[attempts - 1]));
    }

    private void waitForBreaker(BackgroundTask task, String type) {
        if (pastDeadline(task)) {
            meters.counter("contract_connector_notifications", "type", type, "outcome", "failed")
                    .increment();
            giveUp(task, "Connector notification " + type + " (breaker open)", type);
            return;
        }
        tasks.retryAt(task.id(), task.attempts(), clock.instant().plusSeconds(1));
    }

    private boolean pastDeadline(BackgroundTask task) {
        Instant deadline = task.createdAt().plus(properties.establishmentTimeout());
        return clock.instant().isAfter(deadline);
    }

    private void giveUp(BackgroundTask task, String what, String type) {
        tasks.failed(task.id(), task.attempts() + 1);
        LOG.atError()
                .addKeyValue("task", type)
                .addKeyValue("contractNegotiationId", task.contractNegotiationId())
                .log(what + " failed after all retries");
    }
}
