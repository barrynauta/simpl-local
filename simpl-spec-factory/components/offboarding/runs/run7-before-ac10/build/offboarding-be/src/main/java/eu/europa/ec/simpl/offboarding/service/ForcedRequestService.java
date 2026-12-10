package eu.europa.ec.simpl.offboarding.service;

import eu.europa.ec.simpl.offboarding.domain.CheckOutcome;
import eu.europa.ec.simpl.offboarding.domain.Checks;
import eu.europa.ec.simpl.offboarding.domain.Enums.RequestState;
import eu.europa.ec.simpl.offboarding.domain.ExpiryCalculator;
import eu.europa.ec.simpl.offboarding.domain.ForcedRequest;
import eu.europa.ec.simpl.offboarding.domain.OffboardingException;
import eu.europa.ec.simpl.offboarding.domain.OffboardingRecord;
import eu.europa.ec.simpl.offboarding.domain.OffboardingRecord.ForcedRequestSummary;
import eu.europa.ec.simpl.offboarding.domain.ParticipantInfo;
import eu.europa.ec.simpl.offboarding.domain.ProblemType;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

/** The forced off-boarding with four eyes (OFFB-25, OFFB-26, AD-20). */
@RequiredArgsConstructor
public class ForcedRequestService {
    private final ParticipantReader participants;
    private final Stores.Attempts attempts;
    private final Stores.Locks locks;
    private final Stores.ForcedRequests requests;
    private final OffboardingService offboardings;
    private final CheckRunner checkRunner;
    private final ChangeRunner changeRunner;
    private final AttemptRecorder recorder;
    private final ExpiryCalculator expiry;
    private final DomainClock clock;
    private final Duration callDeadline;

    public ForcedRequest create(UUID participantId, String reason, Operator operator) {
        ParticipantInfo participant = participants.read(participantId, Deadline.in(callDeadline));
        Instant now = clock.now();
        if (OffboardingService.store(() -> locks.isHeld(participantId) || requests.pendingExists(participantId, now))) {
            throw new OffboardingException(
                    ProblemType.RESOURCE_IN_USE,
                    "A forced off-boarding request or an attempt for this participant is already pending");
        }
        ParticipantReader.requireActive(participant);
        OffboardingRecord latest = OffboardingService.store(() -> attempts.latestEnded(participantId))
                .filter(a -> a.result() == eu.europa.ec.simpl.offboarding.domain.Enums.Result.STOPPED)
                .filter(a -> Checks.forceable(a.checks()))
                .orElseThrow(() -> new OffboardingException(
                        ProblemType.INVALID_STATE,
                        "Only an attempt stopped by checks that could not be performed can be forced"));
        ForcedRequest request = new ForcedRequest(
                UUID.randomUUID(),
                participantId,
                RequestState.PENDING,
                reason,
                latest.id(),
                operator.subject(),
                now,
                expiry.expiresAt(now),
                null,
                null,
                null);
        if (!OffboardingService.store(() -> requests.insert(request, now))) {
            throw new OffboardingException(
                    ProblemType.RESOURCE_IN_USE,
                    "A forced off-boarding request for this participant is already pending");
        }
        return request;
    }

    public List<ForcedRequest> list(UUID participantId, Set<RequestState> states) {
        participants.read(participantId, Deadline.in(callDeadline));
        Instant now = clock.now();
        return OffboardingService.store(() -> requests.list(participantId, 100)).stream()
                .map(r -> r.at(now))
                .filter(r -> states.isEmpty() || states.contains(r.state()))
                .toList();
    }

    public ForcedRequest cancel(UUID participantId, UUID requestId, Operator operator) {
        participants.read(participantId, Deadline.in(callDeadline));
        ForcedRequest request = find(participantId, requestId);
        Instant now = clock.now();
        if (request.at(now).state() != RequestState.PENDING
                || !OffboardingService.store(() -> requests.cancel(requestId, operator.subject(), now))) {
            throw new OffboardingException(ProblemType.INVALID_STATE, "The request is not pending");
        }
        return find(participantId, requestId);
    }

    /** Confirmation: lock, then state (A30), then the operator (F1), then the participant status, then the checks. */
    public OffboardingRecord confirm(UUID participantId, UUID requestId, Operator operator, String correlationId) {
        Deadline call = Deadline.in(callDeadline);
        ParticipantInfo participant = participants.read(participantId, call);
        ForcedRequest request = find(participantId, requestId);
        UUID attemptId = UUID.randomUUID();
        return offboardings.underLock(participantId, attemptId, () -> {
            Instant now = clock.now();
            if (request.at(now).state() != RequestState.PENDING) {
                throw new OffboardingException(ProblemType.INVALID_STATE, "The request is not pending");
            }
            if (request.requestedBy().equals(operator.subject())) {
                throw new OffboardingException(
                        ProblemType.SAME_OPERATOR, "A second operator must confirm this request");
            }
            ParticipantReader.requireActive(participant);
            List<CheckOutcome> checks = checkRunner.run(participant, operator, call);
            ForcedRequestSummary summary =
                    new ForcedRequestSummary(requestId, request.requestedBy(), operator.subject(), request.reason());
            Attempt attempt = new Attempt(
                    attemptId,
                    participant,
                    operator.subject(),
                    clock.now(),
                    request.reason(),
                    checks,
                    summary,
                    correlationId);
            if (!OffboardingService.store(
                    () -> requests.confirm(requestId, operator.subject(), attemptId, clock.now()))) {
                throw new OffboardingException(ProblemType.INVALID_STATE, "The request is not pending");
            }
            if (Checks.anyFailed(checks)) {
                return recorder.stopped(attempt);
            }
            return changeRunner.run(attempt, operator, call);
        });
    }

    private ForcedRequest find(UUID participantId, UUID requestId) {
        return OffboardingService.store(() -> requests.find(participantId, requestId))
                .orElseThrow(
                        () -> new OffboardingException(ProblemType.RESOURCE_NOT_FOUND, "The request does not exist"));
    }
}
