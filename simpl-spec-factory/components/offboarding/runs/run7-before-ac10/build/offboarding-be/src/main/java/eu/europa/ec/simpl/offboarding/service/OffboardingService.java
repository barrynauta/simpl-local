package eu.europa.ec.simpl.offboarding.service;

import eu.europa.ec.simpl.offboarding.domain.CheckOutcome;
import eu.europa.ec.simpl.offboarding.domain.Checks;
import eu.europa.ec.simpl.offboarding.domain.Enums.ParticipantStatus;
import eu.europa.ec.simpl.offboarding.domain.OffboardingException;
import eu.europa.ec.simpl.offboarding.domain.OffboardingRecord;
import eu.europa.ec.simpl.offboarding.domain.ParticipantInfo;
import eu.europa.ec.simpl.offboarding.domain.ProblemType;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;

/**
 * offboardParticipant and getOffboarding (OFFB-1 to OFFB-12): participant read, lock, checks, then the change steps.
 */
@Slf4j
@RequiredArgsConstructor
public class OffboardingService {
    private final ParticipantReader participants;
    private final Stores.Attempts attempts;
    private final Stores.Locks locks;
    private final CheckRunner checkRunner;
    private final ChangeRunner changeRunner;
    private final AttemptRecorder recorder;
    private final DomainClock clock;
    private final Duration callDeadline;
    private final Duration lockTtl;

    public OffboardingRecord offboard(UUID participantId, String reason, Operator operator, String correlationId) {
        Deadline call = Deadline.in(callDeadline);
        ParticipantInfo participant = participants.read(participantId, call);
        ParticipantReader.requireNotOffboardedNorAuthority(participant);
        UUID attemptId = UUID.randomUUID();
        return underLock(participantId, attemptId, () -> {
            boolean repeat = participant.status() == ParticipantStatus.OFFBOARDING
                    && store(() -> attempts.changeFlowStartedBefore(participantId));
            List<CheckOutcome> checks = repeat ? List.of() : checkRunner.run(participant, operator, call);
            Attempt attempt = new Attempt(
                    attemptId, participant, operator.subject(), clock.now(), reason, checks, null, correlationId);
            if (!repeat && !Checks.allPass(checks)) {
                return recorder.stopped(attempt);
            }
            return changeRunner.run(attempt, operator, call);
        });
    }

    public OffboardingRecord get(UUID participantId, UUID offboardingId) {
        return store(() -> attempts.find(participantId, offboardingId))
                .orElseThrow(
                        () -> new OffboardingException(ProblemType.RESOURCE_NOT_FOUND, "The attempt does not exist"));
    }

    /** Runs the work under the per-participant lock; only the owner releases it (AD-16). */
    <T> T underLock(UUID participantId, UUID owner, Supplier<T> work) {
        boolean acquired = store(() -> locks.tryAcquire(participantId, owner, lockTtl));
        if (!acquired) {
            throw new OffboardingException(
                    ProblemType.RESOURCE_IN_USE, "An off-boarding of this participant is already running");
        }
        try {
            return work.get();
        } catch (StoreUnavailableException e) {
            throw new OffboardingException(ProblemType.DEPENDENCY_UNAVAILABLE, "The store is unavailable", e);
        } finally {
            try {
                locks.release(participantId, owner);
            } catch (RuntimeException e) {
                log.warn("lock of participant {} not released; it expires: {}", participantId, e.getMessage());
            }
        }
    }

    /** A store call; a store failure answers 503 dependencyUnavailable. */
    static <T> T store(Supplier<T> call) {
        try {
            return call.get();
        } catch (DataAccessException e) {
            throw new OffboardingException(ProblemType.DEPENDENCY_UNAVAILABLE, "The store is unavailable", e);
        }
    }
}
