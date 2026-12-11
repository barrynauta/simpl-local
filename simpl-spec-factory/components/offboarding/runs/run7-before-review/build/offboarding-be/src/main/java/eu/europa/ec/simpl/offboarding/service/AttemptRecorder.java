package eu.europa.ec.simpl.offboarding.service;

import eu.europa.ec.simpl.offboarding.domain.EmailRenderer;
import eu.europa.ec.simpl.offboarding.domain.Enums.NotificationState;
import eu.europa.ec.simpl.offboarding.domain.Enums.ParticipantStatus;
import eu.europa.ec.simpl.offboarding.domain.Enums.Result;
import eu.europa.ec.simpl.offboarding.domain.OffboardingRecord;
import eu.europa.ec.simpl.offboarding.domain.OffboardingRecord.ParticipantState;
import eu.europa.ec.simpl.offboarding.observability.AttemptLog;
import eu.europa.ec.simpl.offboarding.service.Stores.EndEntry;
import eu.europa.ec.simpl.offboarding.service.Stores.EndWrite;
import eu.europa.ec.simpl.offboarding.service.Stores.HeldEmail;
import eu.europa.ec.simpl.offboarding.service.Stores.StartEntry;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;

/** Writes the start and end entries of an attempt and builds the answer (AD-12, AD-24, M5). */
@Slf4j
@RequiredArgsConstructor
public class AttemptRecorder {
    private final Stores.Attempts attempts;
    private final DomainClock clock;
    private final EmailRenderer renderer;
    private final AttemptLog attemptLog;

    /** A STOPPED attempt is written in one go; the participant keeps its status. */
    public OffboardingRecord stopped(Attempt attempt) {
        EndEntry end =
                end(attempt, Result.STOPPED, new Counts(), attempt.participant().status(), false, null);
        try {
            attempts.writeStopped(start(attempt, false), end);
        } catch (DataAccessException e) {
            throw new StoreUnavailableException("the attempt could not be recorded", e);
        }
        return logged(record(start(attempt, false), end, NotificationState.NOT_APPLICABLE));
    }

    /** Writes the start entry and holds the e-mail before any change; failure means nothing changed. */
    public void writeStart(Attempt attempt) {
        try {
            attempts.writeStart(
                    start(attempt, true),
                    new HeldEmail(
                            attempt.participant().applicantEmail(),
                            attempt.participant().organization()));
        } catch (DataAccessException e) {
            throw new StoreUnavailableException("the start entry could not be written", e);
        }
    }

    /** Closes a start entry as void: not an attempt (OFFB-3/AC9). Errors are logged; the recovery job retries. */
    public void closeVoid(Attempt attempt) {
        try {
            attempts.writeEnd(end(attempt, Result.VOID, new Counts(), ParticipantStatus.ACTIVE, false, null), null);
        } catch (RuntimeException e) {
            log.warn("start entry {} could not be closed as void: {}", attempt.id(), e.getMessage());
        }
    }

    /** Writes the end entry; a second completion ends INTERRUPTED (A39). Store failure: 503 (A38). */
    public OffboardingRecord finish(Attempt attempt, Result result, Counts counts, ParticipantStatus status) {
        EndEntry end = end(attempt, result, counts, status, false, null);
        try {
            if (attempts.writeEnd(end, emailFor(attempt, end)) == EndWrite.ANOTHER_ATTEMPT_COMPLETED) {
                end = end(
                        attempt,
                        Result.INTERRUPTED,
                        counts,
                        ParticipantStatus.OFFBOARDED,
                        false,
                        OffboardingRecord.ANOTHER_ATTEMPT_COMPLETED);
                attempts.writeEnd(end, null);
            }
        } catch (DataAccessException e) {
            throw new StoreUnavailableException("the end entry could not be written", e);
        }
        return logged(record(start(attempt, true), end, notification(attempt, end)));
    }

    /** The recovery job closes an open attempt: counts 0, recovered true (AD-24); logged like every attempt. */
    public OffboardingRecord recovered(Attempt attempt, Result result, ParticipantStatus status) {
        EndEntry end = end(attempt, result, new Counts(), status, true, null);
        if (attempts.writeEnd(end, emailFor(attempt, end)) == EndWrite.ANOTHER_ATTEMPT_COMPLETED) {
            end = end(
                    attempt,
                    Result.INTERRUPTED,
                    new Counts(),
                    ParticipantStatus.OFFBOARDED,
                    true,
                    OffboardingRecord.ANOTHER_ATTEMPT_COMPLETED);
            attempts.writeEnd(end, null);
        }
        return logged(record(start(attempt, true), end, notification(attempt, end)));
    }

    EmailRenderer.Email emailFor(Attempt attempt, EndEntry end) {
        if (!completes(end.result()) || attempt.participant().applicantEmail() == null) {
            return null;
        }
        return renderer.render(
                attempt.participant().organization(),
                attempt.participant().id().toString(),
                attempt.id().toString(),
                end.finishedAt());
    }

    private NotificationState notification(Attempt attempt, EndEntry end) {
        try {
            return attempts.notification(attempt.id());
        } catch (RuntimeException e) {
            if (!completes(end.result())) {
                return NotificationState.NOT_APPLICABLE;
            }
            return attempt.participant().applicantEmail() == null
                    ? NotificationState.NO_ADDRESS
                    : NotificationState.QUEUED;
        }
    }

    static boolean completes(Result result) {
        return result == Result.COMPLETED || result == Result.FORCED;
    }

    private OffboardingRecord logged(OffboardingRecord record) {
        attemptLog.attempt(record);
        return record;
    }

    StartEntry start(Attempt attempt, boolean checksPassed) {
        return new StartEntry(
                attempt.id(),
                attempt.participant().id(),
                attempt.requestedBy(),
                attempt.requestedAt(),
                attempt.reason(),
                attempt.checks(),
                checksPassed,
                attempt.forced(),
                attempt.correlationId());
    }

    private EndEntry end(
            Attempt attempt,
            Result result,
            Counts counts,
            ParticipantStatus status,
            boolean recovered,
            String interruptionReason) {
        java.time.Instant finished = clock.now();
        if (finished.isBefore(attempt.requestedAt())) {
            finished = attempt.requestedAt();
        }
        return new EndEntry(
                attempt.id(),
                attempt.participant().id(),
                result,
                finished,
                status,
                counts.revokedCredentials(),
                counts.failedRevocations(),
                counts.disabledUserIds().size(),
                counts.disabledUserIds(),
                counts.failedAccounts(),
                recovered,
                interruptionReason);
    }

    /** Builds the Offboarding answer from the two entries. */
    public static OffboardingRecord record(StartEntry start, EndEntry end, NotificationState notification) {
        return new OffboardingRecord(
                start.id(),
                new ParticipantState(start.participantId(), end.participantStatus()),
                start.requestedBy(),
                start.requestedAt(),
                end.finishedAt(),
                start.reason(),
                end.result(),
                start.checks() == null ? List.of() : start.checks(),
                end.revokedCredentials(),
                end.failedRevocations(),
                end.disabledAccounts(),
                end.disabledUserIds() == null ? List.of() : end.disabledUserIds(),
                end.failedAccounts(),
                notification,
                end.recovered() ? Boolean.TRUE : null,
                start.forced(),
                end.interruptionReason());
    }
}
