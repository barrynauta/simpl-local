package eu.simpl.offboarding.service;

import eu.simpl.offboarding.client.AgentClient;
import eu.simpl.offboarding.client.Neighbours;
import eu.simpl.offboarding.client.TokenService;
import eu.simpl.offboarding.config.OffboardingProperties;
import eu.simpl.offboarding.domain.ApiProblem;
import eu.simpl.offboarding.domain.CheckEvaluator;
import eu.simpl.offboarding.domain.CheckEvaluator.AgentAnswer;
import eu.simpl.offboarding.domain.CheckEvaluator.AgentSelection;
import eu.simpl.offboarding.domain.EmailRenderer;
import eu.simpl.offboarding.domain.ProblemType;
import eu.simpl.offboarding.domain.Types.Agent;
import eu.simpl.offboarding.domain.Types.CheckOutcome;
import eu.simpl.offboarding.domain.Types.CheckType;
import eu.simpl.offboarding.domain.Types.ForcedSummary;
import eu.simpl.offboarding.domain.Types.Outcome;
import eu.simpl.offboarding.domain.Types.Participant;
import eu.simpl.offboarding.domain.Types.ParticipantStatus;
import eu.simpl.offboarding.domain.Types.Result;
import eu.simpl.offboarding.store.OffboardingStore;
import eu.simpl.offboarding.store.Records.Attempt;
import eu.simpl.offboarding.store.Records.EndEntry;
import eu.simpl.offboarding.store.Records.HeldEmail;
import eu.simpl.offboarding.store.Records.StartEntry;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

/** The off-boarding flow (sections 4.1 to 4.9 of ARCHITECTURE.md). */
@Service
public class OffboardingService {

    static final String ANOTHER_ATTEMPT_COMPLETED = "ANOTHER_ATTEMPT_COMPLETED";

    /** The caller: token subject and the raw token (for the exchange, never forwarded). */
    public record Operator(String subject, String token) {
    }

    /** The context of one run. */
    private record Run(Participant participant, String reason, Operator operator, UUID owner, Instant started,
                       boolean repeat, ForcedSummary forced, UUID attemptId) {
    }

    private final Neighbours neighbours;
    private final AgentClient agents;
    private final TokenService tokens;
    private final OffboardingStore store;
    private final OffboardingProperties props;
    private final AttemptLog attemptLog;
    private final OutboxRelay relay;
    private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();

    public OffboardingService(Neighbours neighbours, AgentClient agents, TokenService tokens, OffboardingStore store,
                              OffboardingProperties props, AttemptLog attemptLog, OutboxRelay relay) {
        this.neighbours = neighbours;
        this.agents = agents;
        this.tokens = tokens;
        this.store = store;
        this.props = props;
        this.attemptLog = attemptLog;
        this.relay = relay;
    }

    // ------------------------------------------------------------------ offboardParticipant

    public Attempt offboard(UUID participantId, String reason, Operator operator) {
        Instant started = now();
        Participant p = readParticipant(participantId);
        ensureOffboardable(p);
        UUID owner = UUID.randomUUID();
        takeLock(participantId, owner);
        LockHolder lock = new LockHolder(participantId, owner);
        try {
            p = readParticipant(participantId);
            ensureOffboardable(p);
            boolean repeat = p.status() == ParticipantStatus.OFFBOARDING && hasPassedChecks(participantId);
            return execute(new Run(p, reason, operator, owner, started, repeat, null, UUID.randomUUID()), lock);
        } finally {
            lock.release();
        }
    }

    // ------------------------------------------------------------------ confirmForcedOffboardingRequest

    public Attempt confirmForced(UUID participantId, UUID requestId, Operator operator, ForcedRequests forced) {
        Instant started = now();
        Participant p = readParticipant(participantId);
        var request = forced.pendingForConfirmation(participantId, requestId, operator.subject());
        ensureActiveNotAuthority(p);
        UUID owner = UUID.randomUUID();
        takeLock(participantId, owner);
        LockHolder lock = new LockHolder(participantId, owner);
        try {
            p = readParticipant(participantId);
            ensureActiveNotAuthority(p);
            UUID attemptId = UUID.randomUUID();
            if (!guardStore(() -> store.confirmForced(requestId, operator.subject(), attemptId))) {
                throw new ApiProblem(ProblemType.INVALID_STATE, "The request is not pending");
            }
            ForcedSummary summary = new ForcedSummary(requestId, request.requestedBy(), operator.subject(),
                    request.reason());
            return execute(new Run(p, request.reason(), operator, owner, started, false, summary, attemptId), lock);
        } finally {
            lock.release();
        }
    }

    // ------------------------------------------------------------------ common flow

    private Attempt execute(Run run, LockHolder lock) {
        Supplier<String> exchanged = memoize(() -> tokens.exchange(run.operator().token()));
        List<CheckOutcome> checks = run.repeat() ? List.of() : runChecks(run, exchanged);
        boolean stop = run.forced() == null ? CheckEvaluator.stopsOrdinary(checks) : CheckEvaluator.stopsForced(checks);
        StartEntry start = new StartEntry(run.attemptId(), run.participant().id(), run.operator().subject(),
                run.started(), run.reason(), checks, !stop, run.owner(), run.forced());
        if (stop) {
            return recordStopped(start, run.participant().status());
        }
        guardStore(() -> {
            store.insertStart(start, new HeldEmail(run.participant().applicantEmail(),
                    EmailRenderer.clean(run.participant().organization())));
            return null;
        });
        if (run.participant().status() == ParticipantStatus.ACTIVE) {
            markOffboarding(run, lock);
        }
        ChangeSteps steps = new ChangeSteps(neighbours, run.participant().id(), run.attemptId(),
                run.operator().subject(), exchanged);
        ChangeSteps.Ending ending = runChanges(steps, run.started().plus(props.callDeadline()));
        Result result = ending == ChangeSteps.Ending.OFFBOARDED
                ? (run.forced() == null ? Result.COMPLETED : Result.FORCED) : Result.INTERRUPTED;
        return recordEnd(run, start, steps, result, lock);
    }

    private Attempt recordStopped(StartEntry start, ParticipantStatus status) {
        EndEntry end = new EndEntry(start.id(), start.participantId(), now(), Result.STOPPED, status, 0, 0, List.of(),
                0, false, null);
        guardStore(() -> {
            store.insertStopped(start, end);
            return null;
        });
        Attempt attempt = new Attempt(start, end, eu.simpl.offboarding.domain.Types.NotificationState.NOT_APPLICABLE);
        attemptLog.recorded(attempt);
        return attempt;
    }

    /** The Offboarding mark; a lost answer is read back (M5); 503 only before any change or per A38 (a). */
    private void markOffboarding(Run run, LockHolder lock) {
        UUID pid = run.participant().id();
        boolean ok;
        try {
            ok = neighbours.setStatus(pid, ParticipantStatus.OFFBOARDING);
        } catch (RuntimeException e) {
            ok = false;
        }
        if (ok) {
            return;
        }
        Neighbours.ParticipantRead back = neighbours.readParticipant(pid);
        if (back instanceof Neighbours.Found(Participant read) && read.status() != ParticipantStatus.ACTIVE) {
            return;
        }
        if (back instanceof Neighbours.Found) {
            try {
                store.closeVoid(run.attemptId(), pid, now());
            } catch (DataAccessException e) {
                lock.keep();
            }
            throw new ApiProblem(ProblemType.DEPENDENCY_UNAVAILABLE, "The participant could not be set to Offboarding");
        }
        lock.keep();
        throw new ApiProblem(ProblemType.DEPENDENCY_UNAVAILABLE, "The status of the participant could not be read back");
    }

    private ChangeSteps.Ending runChanges(ChangeSteps steps, Instant deadline) {
        Future<ChangeSteps.Ending> future = executor.submit(steps::run);
        try {
            long remaining = Math.max(1, Duration.between(now(), deadline).toMillis());
            return future.get(remaining, TimeUnit.MILLISECONDS);
        } catch (TimeoutException e) {
            future.cancel(true);
            return ChangeSteps.Ending.STEP_FAILED;
        } catch (ExecutionException e) {
            return ChangeSteps.Ending.STEP_FAILED;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            future.cancel(true);
            return ChangeSteps.Ending.STEP_FAILED;
        }
    }

    private Attempt recordEnd(Run run, StartEntry start, ChangeSteps steps, Result result, LockHolder lock) {
        UUID pid = run.participant().id();
        boolean done = result != Result.INTERRUPTED;
        List<UUID> disabled = List.copyOf(steps.disabledUserIds);
        int failedAccounts = steps.accountReadFailed() ? 0 : steps.failedAccounts.get();
        EndEntry end = new EndEntry(start.id(), pid, now(), result,
                done ? ParticipantStatus.OFFBOARDED : ParticipantStatus.OFFBOARDING, steps.revoked.get(),
                steps.failedRevocations.get(), disabled, failedAccounts, false, null);
        EmailRenderer.Email email = EmailRenderer.render(emailSettings(), run.participant().organization(), pid,
                start.id(), end.finishedAt());
        try {
            try {
                store.insertEnd(end, email.subject(), email.body());
            } catch (DuplicateKeyException e) {
                end = new EndEntry(start.id(), pid, end.finishedAt(), Result.INTERRUPTED, ParticipantStatus.OFFBOARDED,
                        end.revokedCredentials(), end.failedRevocations(), disabled, failedAccounts, false,
                        ANOTHER_ATTEMPT_COMPLETED);
                store.insertEnd(end, null, null);
            }
        } catch (DataAccessException e) {
            lock.keep();
            throw new ApiProblem(ProblemType.DEPENDENCY_UNAVAILABLE, "The attempt could not be recorded");
        }
        Attempt attempt = new Attempt(start, end, safeNotification(start.id(), end.result()));
        attemptLog.recorded(attempt);
        if (attempt.notification() == eu.simpl.offboarding.domain.Types.NotificationState.QUEUED) {
            relay.trigger();
        }
        return attempt;
    }

    private eu.simpl.offboarding.domain.Types.NotificationState safeNotification(UUID attemptId, Result result) {
        try {
            return store.notificationOf(attemptId, result);
        } catch (DataAccessException e) {
            return result == Result.COMPLETED || result == Result.FORCED
                    ? eu.simpl.offboarding.domain.Types.NotificationState.QUEUED
                    : eu.simpl.offboarding.domain.Types.NotificationState.NOT_APPLICABLE;
        }
    }

    // ------------------------------------------------------------------ checks

    private List<CheckOutcome> runChecks(Run run, Supplier<String> exchanged) {
        Participant p = run.participant();
        Instant checksDeadline = run.started().plus(props.checksDeadline());
        AgentSelection selection = CheckEvaluator.selectAgents(p.agents(), props.maxAgents());
        boolean agentsRecorded = !p.agents().isEmpty();
        Set<String> credentialIds = p.agents().stream().map(Agent::credentialId).filter(Objects::nonNull)
                .collect(Collectors.toSet());
        CompletableFuture<Boolean> held = agentsRecorded ? CompletableFuture.completedFuture(Boolean.TRUE)
                : CompletableFuture.supplyAsync(() -> heldAnyCredential(p.id(), exchanged), executor);
        Map<String, CompletableFuture<AgentAnswer>> asked = new LinkedHashMap<>();
        for (String fqdn : selection.toAsk()) {
            asked.put(fqdn, CompletableFuture.supplyAsync(() -> agents.ask(fqdn, credentialIds, checksDeadline),
                    executor));
        }
        CompletableFuture<CheckOutcome> resource = held.thenApplyAsync(h ->
                CheckEvaluator.resourceCheckApplies(p.roles(), agentsRecorded, h)
                        ? CheckEvaluator.resourceOutcome(neighbours.activeResourceDescriptions(p.id(), checksDeadline))
                        : CheckEvaluator.resourceNotApplicable(), executor);
        Map<String, AgentAnswer> answers = new LinkedHashMap<>();
        asked.forEach((fqdn, f) -> answers.put(fqdn, await(f, checksDeadline, AgentAnswer.notPossible())));
        Boolean heldAny = await(held, checksDeadline, null);
        List<CheckOutcome> checks = new ArrayList<>();
        checks.add(CheckEvaluator.contractOutcome(agentsRecorded, selection, answers, heldAny));
        checks.add(await(resource, checksDeadline,
                CheckOutcome.of(CheckType.ACTIVE_RESOURCE_DESCRIPTIONS, Outcome.NOT_POSSIBLE)));
        return checks;
    }

    private Boolean heldAnyCredential(UUID participantId, Supplier<String> exchanged) {
        try {
            return neighbours.heldAnyCredential(participantId, exchanged.get());
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static <T> T await(CompletableFuture<T> future, Instant deadline, T fallback) {
        try {
            long remaining = Duration.between(Instant.now(), deadline).toMillis();
            if (remaining <= 0) {
                return future.isDone() && !future.isCompletedExceptionally() ? future.getNow(fallback) : fallback;
            }
            T value = future.get(remaining, TimeUnit.MILLISECONDS);
            return value == null ? fallback : value;
        } catch (TimeoutException | ExecutionException e) {
            return fallback;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return fallback;
        }
    }

    // ------------------------------------------------------------------ guards

    Participant readParticipant(UUID participantId) {
        Neighbours.ParticipantRead read = neighbours.readParticipant(participantId);
        if (read instanceof Neighbours.NotFound) {
            throw new ApiProblem(ProblemType.RESOURCE_NOT_FOUND, "The participant does not exist");
        }
        if (read instanceof Neighbours.Found(Participant p)) {
            return p;
        }
        throw new ApiProblem(ProblemType.DEPENDENCY_UNAVAILABLE, "The Identity Provider is unavailable");
    }

    private static void ensureOffboardable(Participant p) {
        if (p.isAuthority()) {
            throw new ApiProblem(ProblemType.INVALID_STATE, "The governance authority cannot be offboarded");
        }
        if (p.status() == ParticipantStatus.OFFBOARDED) {
            throw new ApiProblem(ProblemType.INVALID_STATE, "The participant is already offboarded");
        }
    }

    static void ensureActiveNotAuthority(Participant p) {
        if (p.isAuthority()) {
            throw new ApiProblem(ProblemType.INVALID_STATE, "The governance authority cannot be offboarded");
        }
        if (p.status() != ParticipantStatus.ACTIVE) {
            throw new ApiProblem(ProblemType.INVALID_STATE, "The participant is not active");
        }
    }

    private void takeLock(UUID participantId, UUID owner) {
        boolean locked = guardStore(() -> store.tryLock(participantId, owner, props.lockTtl()));
        if (!locked) {
            throw new ApiProblem(ProblemType.RESOURCE_IN_USE, "An off-boarding of this participant is already running");
        }
    }

    private boolean hasPassedChecks(UUID participantId) {
        return guardStore(() -> store.hasPassedChecks(participantId));
    }

    static <T> T guardStore(Supplier<T> work) {
        try {
            return work.get();
        } catch (DataAccessException e) {
            throw new ApiProblem(ProblemType.DEPENDENCY_UNAVAILABLE, "The store of the service is unavailable");
        }
    }

    EmailRenderer.Settings emailSettings() {
        return new EmailRenderer.Settings(props.dataSpaceName(), props.authorityName(), props.authorityContact(),
                props.zone());
    }

    static Instant now() {
        return Instant.now().truncatedTo(ChronoUnit.MILLIS);
    }

    private static <T> Supplier<T> memoize(Supplier<T> supplier) {
        return new Supplier<>() {
            private T value;

            @Override
            public synchronized T get() {
                if (value == null) {
                    value = supplier.get();
                }
                return value;
            }
        };
    }

    /** Releases the lock unless an A38 case keeps it for the recovery job. */
    private final class LockHolder {
        private final UUID participantId;
        private final UUID owner;
        private boolean keep;

        LockHolder(UUID participantId, UUID owner) {
            this.participantId = participantId;
            this.owner = owner;
        }

        void keep() {
            keep = true;
        }

        void release() {
            if (keep) {
                return;
            }
            try {
                store.releaseLock(participantId, owner);
            } catch (DataAccessException e) {
                // the lock expires by itself (C19)
            }
        }
    }
}
