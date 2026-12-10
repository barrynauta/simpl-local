package eu.europa.ec.simpl.offboarding.service;

import eu.europa.ec.simpl.offboarding.domain.Enums.ParticipantStatus;
import eu.europa.ec.simpl.offboarding.domain.Enums.Result;
import eu.europa.ec.simpl.offboarding.domain.ParticipantInfo;
import eu.europa.ec.simpl.offboarding.observability.JobMetrics;
import eu.europa.ec.simpl.offboarding.service.Stores.OpenAttempt;
import eu.europa.ec.simpl.offboarding.service.Stores.StartEntry;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;

/**
 * Closes every attempt without an end entry whose lock is gone (AD-24, A38): by the status read back, void when
 * ACTIVE, COMPLETED or FORCED (recovered, e-mail released) when OFFBOARDED, INTERRUPTED otherwise. Every open
 * attempt gets its turn each round; one that cannot be closed never holds back the others (REG-005).
 */
@RequiredArgsConstructor
public class RecoveryService {
    static final String JOB = "recovery";
    static final int PAGE = 50;
    private final Stores.Attempts attempts;
    private final Ports.IdentityProvider identityProvider;
    private final AttemptRecorder recorder;
    private final JobMetrics metrics;
    private final Duration callTimeout;

    /** One round; returns how many attempts were closed. */
    public int runRound() {
        metrics.run(JOB);
        Instant roundStart = Instant.now();
        int closed = 0;
        List<OpenAttempt> page = attempts.openAttempts(roundStart, PAGE);
        while (!page.isEmpty()) {
            for (OpenAttempt open : page) {
                closed += close(open) ? 1 : 0;
            }
            page = attempts.openAttempts(roundStart, PAGE);
        }
        metrics.items(JOB, closed);
        return closed;
    }

    boolean close(OpenAttempt open) {
        StartEntry start = open.start();
        attempts.markRecoveryTry(start.id(), Instant.now());
        try {
            ParticipantStatus status = identityProvider.getStatus(start.participantId(), Deadline.in(callTimeout));
            Attempt attempt = attempt(open);
            if (status == ParticipantStatus.ACTIVE) {
                recorder.closeVoid(attempt);
            } else if (status == ParticipantStatus.OFFBOARDED) {
                recorder.recovered(attempt, start.forced() != null ? Result.FORCED : Result.COMPLETED, status);
            } else {
                recorder.recovered(attempt, Result.INTERRUPTED, status);
            }
            return true;
        } catch (RuntimeException e) {
            metrics.failure(JOB, start.id().toString(), e.getMessage());
            return false;
        }
    }

    static Attempt attempt(OpenAttempt open) {
        StartEntry s = open.start();
        ParticipantInfo participant = new ParticipantInfo(
                s.participantId(),
                open.email() == null ? null : open.email().organization(),
                open.email() == null ? null : open.email().recipient(),
                false,
                ParticipantStatus.OFFBOARDING,
                List.of(),
                List.of());
        return new Attempt(
                s.id(),
                participant,
                s.requestedBy(),
                s.requestedAt(),
                s.reason(),
                s.checks(),
                s.forced(),
                s.correlationId());
    }
}
