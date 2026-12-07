package eu.simpl.offboarding.service;

import eu.simpl.offboarding.clients.Deadline;
import eu.simpl.offboarding.clients.IdpClient;
import eu.simpl.offboarding.config.OffboardingProperties;
import eu.simpl.offboarding.domain.CheckOutcome;
import eu.simpl.offboarding.domain.CheckRules;
import eu.simpl.offboarding.domain.Participant;
import eu.simpl.offboarding.domain.Types.ParticipantStatus;
import eu.simpl.offboarding.observability.CallContext;
import eu.simpl.offboarding.store.AttemptRecord;
import eu.simpl.offboarding.store.AttemptStore;
import eu.simpl.offboarding.store.SupportStores;
import eu.simpl.offboarding.web.ApiException;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;

/**
 * offboardParticipant (OFFB-1 to OFFB-12) and the shared flow of a confirmed forced request (OFFB-26).
 * Order (m18, D5, D132): participant read (404, 409 invalidState), lock (409 resourceInUse), checks, start
 * entry, Offboarding mark with read-back, change steps under the call deadline, end entry.
 */
@Service
public class OffboardingService {

    private static final Logger LOG = LoggerFactory.getLogger(OffboardingService.class);
    private static final Duration END_MARGIN = Duration.ofMillis(2500);

    private final IdpClient idp;
    private final ChecksRunner checks;
    private final ChangeSteps steps;
    private final Recorder recorder;
    private final AttemptStore attempts;
    private final SupportStores support;
    private final ExecutorService stepsExecutor;
    private final OffboardingProperties props;

    public OffboardingService(IdpClient idp, ChecksRunner checks, ChangeSteps steps, Recorder recorder, AttemptStore attempts,
                              SupportStores support, @Qualifier("stepsExecutor") ExecutorService stepsExecutor, OffboardingProperties props) {
        this.idp = idp;
        this.checks = checks;
        this.steps = steps;
        this.recorder = recorder;
        this.attempts = attempts;
        this.support = support;
        this.stepsExecutor = stepsExecutor;
        this.props = props;
    }

    /** Reads P for an operation: 404 when unknown, 503 when it cannot be read (C8). */
    public Participant readParticipant(UUID participantId, Deadline deadline) {
        IdpClient.ParticipantRead read = idp.getParticipant(participantId, deadline);
        if (read instanceof IdpClient.Found found) {
            return found.participant();
        }
        if (read instanceof IdpClient.NotFound) {
            throw ApiException.notFound("The participant does not exist");
        }
        throw ApiException.unavailable("A dependency is unavailable");
    }

    public AttemptRecord offboard(UUID participantId, String reason, Plan.Operator operator) {
        long started = System.nanoTime();
        Deadline callDeadline = Deadline.of(started, props.callDeadline());
        Participant participant = readParticipant(participantId, callDeadline);
        if (participant.status() == ParticipantStatus.OFFBOARDED) {
            throw ApiException.invalidState("The participant is already offboarded");
        }
        if (participant.isAuthority()) {
            throw ApiException.invalidState("The governance authority cannot be offboarded");
        }
        UUID owner = UUID.randomUUID();
        if (!support.tryLock(participantId, owner, props.lockTtl())) {
            throw ApiException.inUse("An off-boarding of this participant is already running");
        }
        try {
            Plan plan = plan(participant, operator, reason, started, null);
            boolean skip = participant.status() == ParticipantStatus.OFFBOARDING && attempts.checksPassedBefore(participantId);
            List<CheckOutcome> outcomes = skip ? List.of() : checks.run(plan);
            if (!skip && !CheckRules.allPassed(outcomes)) {
                return recorder.stopped(plan, outcomes);
            }
            return change(plan, outcomes);
        } finally {
            unlock(participantId, owner);
        }
    }

    public Plan plan(Participant participant, Plan.Operator operator, String reason, long startedNanos, AttemptRecord.ForcedSummary forced) {
        return new Plan(UUID.randomUUID(), participant, operator, reason, recorder.now(),
                Deadline.of(startedNanos, props.checksDeadline()), Deadline.of(startedNanos, props.callDeadline()), forced,
                CallContext.correlationId());
    }

    /** Start entry, mark, change steps under the deadline, end entry. */
    public AttemptRecord change(Plan plan, List<CheckOutcome> outcomes) {
        try {
            recorder.start(plan, outcomes);
        } catch (DataAccessException e) {
            throw ApiException.unavailable("A dependency is unavailable");
        }
        if (plan.participant().status() == ParticipantStatus.ACTIVE) {
            mark(plan);
        }
        ChangeSteps.Progress progress = new ChangeSteps.Progress();
        runSteps(plan, progress);
        try {
            return recorder.end(plan, outcomes, progress);
        } catch (DataAccessException e) {
            LOG.warn("End entry of attempt {} could not be written; the recovery job closes it", plan.id());
            throw ApiException.unavailable("A dependency is unavailable");
        }
    }

    /** Sets OFFBOARDING; on failure reads the status back (M5, A38, C8). */
    void mark(Plan plan) {
        Deadline deadline = plan.callDeadline();
        if (idp.setStatus(plan.participantId(), ParticipantStatus.OFFBOARDING, deadline)) {
            return;
        }
        Optional<ParticipantStatus> back = idp.getStatus(plan.participantId(), deadline);
        if (back.isEmpty()) {
            throw ApiException.unavailable("A dependency is unavailable");
        }
        if (back.get() == ParticipantStatus.ACTIVE) {
            try {
                recorder.closeVoid(plan.id(), plan.participantId());
            } catch (DataAccessException e) {
                LOG.warn("Void close of attempt {} failed; the recovery job closes it", plan.id());
            }
            throw ApiException.unavailable("A dependency is unavailable");
        }
    }

    void runSteps(Plan plan, ChangeSteps.Progress progress) {
        Deadline stepsDeadline = plan.callDeadline().minus(END_MARGIN);
        CallContext.Snapshot context = CallContext.snapshot();
        Future<?> future;
        try {
            future = stepsExecutor.submit(context.wrap(() -> steps.execute(plan, stepsDeadline, progress)));
        } catch (RejectedExecutionException e) {
            return;
        }
        try {
            future.get(Math.max(1, stepsDeadline.remaining().toMillis()), TimeUnit.MILLISECONDS);
        } catch (TimeoutException e) {
            progress.abandon();
            future.cancel(true);
        } catch (ExecutionException e) {
            LOG.warn("Change steps of attempt {} failed: {}", plan.id(), e.getCause() == null ? "?" : e.getCause().getClass().getSimpleName());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            progress.abandon();
            future.cancel(true);
        }
    }

    private void unlock(UUID participantId, UUID owner) {
        try {
            support.unlock(participantId, owner);
        } catch (DataAccessException e) {
            LOG.warn("Lock of {} not released; it expires", participantId);
        }
    }

    /** getOffboarding (OFFB-11). */
    public AttemptRecord get(UUID participantId, UUID offboardingId) {
        return attempts.find(participantId, offboardingId)
                .orElseThrow(() -> ApiException.notFound("The attempt does not exist"));
    }
}
