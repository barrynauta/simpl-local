package eu.europa.ec.simpl.offboarding.service;

import eu.europa.ec.simpl.offboarding.client.CallContext;
import eu.europa.ec.simpl.offboarding.client.IdentityProviderClient;
import eu.europa.ec.simpl.offboarding.client.IdentityProviderClient.WriteOutcome;
import eu.europa.ec.simpl.offboarding.client.NeighbourUnavailableException;
import eu.europa.ec.simpl.offboarding.client.TokenService;
import eu.europa.ec.simpl.offboarding.config.DomainClock;
import eu.europa.ec.simpl.offboarding.config.OffboardingProperties;
import eu.europa.ec.simpl.offboarding.domain.ApiProblem;
import eu.europa.ec.simpl.offboarding.domain.AttemptRecord;
import eu.europa.ec.simpl.offboarding.domain.CheckEvaluator;
import eu.europa.ec.simpl.offboarding.domain.CheckOutcome;
import eu.europa.ec.simpl.offboarding.domain.Deadline;
import eu.europa.ec.simpl.offboarding.domain.EmailRenderer;
import eu.europa.ec.simpl.offboarding.domain.ForcedRequest;
import eu.europa.ec.simpl.offboarding.domain.InterruptionReason;
import eu.europa.ec.simpl.offboarding.domain.OffboardingResult;
import eu.europa.ec.simpl.offboarding.domain.Participant;
import eu.europa.ec.simpl.offboarding.domain.ParticipantStatus;
import eu.europa.ec.simpl.offboarding.domain.ProblemType;
import eu.europa.ec.simpl.offboarding.domain.RequestState;
import eu.europa.ec.simpl.offboarding.store.AttemptStore;
import eu.europa.ec.simpl.offboarding.store.ForcedRequestStore;
import eu.europa.ec.simpl.offboarding.store.LockStore;
import eu.europa.ec.simpl.offboarding.store.OutboxStore;
import eu.europa.ec.simpl.offboarding.store.StoreUnavailableException;
import java.time.Clock;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import lombok.extern.log4j.Log4j2;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

/**
 * The off-boarding attempt (OB-R01 to OB-R17): read P, take the lock, run the checks, write the start entry, mark
 * Offboarding, run the changes, write the end entry. Also the confirmation of a forced request (AD-20, F2).
 */
@Log4j2
@Service
public class OffboardingService {

    private final ParticipantReader reader;
    private final IdentityProviderClient identityProvider;
    private final TokenService tokens;
    private final CheckRunner checks;
    private final ChangeRunner changes;
    private final AttemptStore attempts;
    private final LockStore locks;
    private final ForcedRequestStore requests;
    private final EmailRenderer renderer;
    private final OffboardingMetrics metrics;
    private final AttemptLogger attemptLogger;
    private final DomainClock domainClock;
    private final Clock systemClock;
    private final OffboardingProperties properties;

    public OffboardingService(
            ParticipantReader reader,
            IdentityProviderClient identityProvider,
            TokenService tokens,
            CheckRunner checks,
            ChangeRunner changes,
            AttemptStore attempts,
            LockStore locks,
            ForcedRequestStore requests,
            EmailRenderer renderer,
            OffboardingMetrics metrics,
            AttemptLogger attemptLogger,
            DomainClock domainClock,
            Clock systemClock,
            OffboardingProperties properties) {
        this.reader = reader;
        this.identityProvider = identityProvider;
        this.tokens = tokens;
        this.checks = checks;
        this.changes = changes;
        this.attempts = attempts;
        this.locks = locks;
        this.requests = requests;
        this.renderer = renderer;
        this.metrics = metrics;
        this.attemptLogger = attemptLogger;
        this.domainClock = domainClock;
        this.systemClock = systemClock;
        this.properties = properties;
    }

    /** offboardParticipant (D132): read P, refuse OFFBOARDED or the authority, then take the lock. */
    public AttemptRecord offboard(UUID participantId, String reason, Operator operator) {
        Deadline call = Deadline.in(systemClock, properties.callDeadline());
        Participant participant = reader.read(participantId, call);
        refuseClosedOrAuthority(participant);
        UUID lockToken = acquire(participantId);
        try {
            Participant current = reader.read(participantId, call);
            refuseClosedOrAuthority(current);
            boolean skipChecks =
                    current.status() == ParticipantStatus.OFFBOARDING && attempts.checksPassedBefore(participantId);
            return run(current, reason, operator, null, lockToken, skipChecks, call);
        } finally {
            release(participantId, lockToken);
        }
    }

    /** confirmForcedOffboardingRequest (A30, D132): request state, then same operator, then the lock, then P. */
    public AttemptRecord confirm(UUID participantId, UUID requestId, Operator operator) {
        Deadline call = Deadline.in(systemClock, properties.callDeadline());
        reader.read(participantId, call);
        ForcedRequest request = pendingRequest(participantId, requestId);
        if (request.requestedBy().equals(operator.id())) {
            throw new ApiProblem(ProblemType.SAME_OPERATOR, "The requester cannot confirm their own request.");
        }
        UUID lockToken = acquire(participantId);
        try {
            Participant current = reader.read(participantId, call);
            refuseClosedOrAuthority(current);
            if (current.status() == ParticipantStatus.OFFBOARDING) {
                // P was changed by another attempt in the meantime (OFFB-26 AC7). Operator patch 12 Dec 2026.
                throw ApiProblem.invalidState("The participant is OFFBOARDING, not ACTIVE.");
            }
            pendingRequest(participantId, requestId);
            return run(current, request.reason(), operator, request, lockToken, false, call);
        } catch (IllegalStateException e) {
            throw ApiProblem.invalidState("The forced request is no longer pending.");
        } finally {
            release(participantId, lockToken);
        }
    }

    /** getOffboarding: P first, then the ended attempt of this participant (AD-24, C18). */
    public AttemptRecord get(UUID participantId, UUID offboardingId) {
        reader.read(participantId, Deadline.in(systemClock, properties.callDeadline()));
        return attempts.find(participantId, offboardingId)
                .orElseThrow(() -> ApiProblem.notFound("The off-boarding attempt does not exist."));
    }

    private ForcedRequest pendingRequest(UUID participantId, UUID requestId) {
        ForcedRequest request = requests.find(participantId, requestId)
                .orElseThrow(() -> ApiProblem.notFound("The forced off-boarding request does not exist."))
                .withEffectiveState(domainClock.instant());
        if (request.state() != RequestState.PENDING) {
            throw ApiProblem.invalidState("The forced off-boarding request is " + request.state() + ".");
        }
        return request;
    }

    private static void refuseClosedOrAuthority(Participant participant) {
        if (participant.authority()) {
            throw ApiProblem.invalidState("The governance authority cannot be off-boarded.");
        }
        if (participant.status() == ParticipantStatus.OFFBOARDED) {
            throw ApiProblem.invalidState("The participant is already offboarded.");
        }
    }

    private UUID acquire(UUID participantId) {
        return locks.tryAcquire(participantId, properties.lockTtl())
                .orElseThrow(() -> ApiProblem.inUse("An off-boarding attempt for this participant is running."));
    }

    private void release(UUID participantId, UUID token) {
        try {
            locks.release(participantId, token);
        } catch (RuntimeException e) {
            log.warn("The lock of {} could not be released; it expires on its own: {}", participantId, e.toString());
        }
    }

    private AttemptRecord run(
            Participant p,
            String reason,
            Operator operator,
            ForcedRequest forced,
            UUID lockToken,
            boolean skipChecks,
            Deadline call) {
        UUID attemptId = UUID.randomUUID();
        Supplier<String> exchanged = memo(() -> tokens.exchange(operator.token()));
        AttemptRecord.ForcedSummary summary = forced == null
                ? null
                : new AttemptRecord.ForcedSummary(forced.id(), forced.requestedBy(), operator.id(), forced.reason());
        ForcedRequestStore.Confirmation confirmation =
                forced == null ? null : new ForcedRequestStore.Confirmation(forced.id(), operator.id(), attemptId);
        java.time.Instant requestedAt = domainClock.instant();

        List<CheckOutcome> outcomes = List.of();
        if (!skipChecks) {
            Deadline checksDeadline =
                    Deadline.in(systemClock, properties.checksDeadline()).earliest(call);
            outcomes = checks.run(p, exchanged, checksDeadline);
            boolean stop = forced == null ? !CheckEvaluator.allPassed(outcomes) : CheckEvaluator.anyFailed(outcomes);
            if (stop) {
                AttemptStore.Start start = new AttemptStore.Start(
                        attemptId, p.id(), operator.id(), requestedAt, reason, outcomes, summary, lockToken);
                AttemptStore.End end = new AttemptStore.End(
                        attemptId,
                        p.id(),
                        OffboardingResult.STOPPED,
                        p.status(),
                        domainClock.instant(),
                        0,
                        0,
                        List.of(),
                        0,
                        false,
                        null);
                attempts.writeStopped(start, end, confirmation);
                return recorded(p.id(), attemptId);
            }
        }
        String token;
        try {
            token = exchanged.get();
        } catch (NeighbourUnavailableException e) {
            throw ApiProblem.unavailable("The operator token could not be exchanged.", e);
        }
        boolean hasAddress = p.applicantEmail() != null && !p.applicantEmail().isBlank();
        OutboxStore.Held held = hasAddress
                ? new OutboxStore.Held(
                        UUID.randomUUID(),
                        attemptId,
                        p.id(),
                        p.applicantEmail(),
                        p.organization(),
                        CallContext.correlationId(),
                        CallContext.outgoingTraceparent())
                : null;
        attempts.writeStart(
                new AttemptStore.Start(
                        attemptId, p.id(), operator.id(), requestedAt, reason, outcomes, summary, lockToken),
                held,
                confirmation);

        if (p.status() != ParticipantStatus.OFFBOARDING) {
            markOffboarding(p.id(), attemptId, call);
        }
        ChangeRunner.Counts counts = changes.run(attemptId, p.id(), operator, token, call);
        OffboardingResult result = !counts.completed()
                ? OffboardingResult.INTERRUPTED
                : forced == null ? OffboardingResult.COMPLETED : OffboardingResult.FORCED;
        java.time.Instant finishedAt = domainClock.instant();
        AttemptStore.End end = new AttemptStore.End(
                attemptId,
                p.id(),
                result,
                counts.status(),
                finishedAt,
                counts.revoked(),
                counts.failedRevocations(),
                counts.disabledUserIds(),
                counts.failedAccounts(),
                false,
                null);
        OutboxStore.Release release = OutboxStore.Release.drop(attemptId);
        if (counts.completed() && hasAddress) {
            EmailRenderer.Rendered mail = renderer.render(p.organization(), p.id(), attemptId, finishedAt);
            release = new OutboxStore.Release(attemptId, true, mail.subject(), mail.message());
        }
        try {
            attempts.writeEnd(end, release);
        } catch (DuplicateKeyException e) {
            if (attempts.hasEnd(attemptId)) {
                log.info("Attempt {} was already closed by the recovery job", attemptId);
                return recorded(p.id(), attemptId);
            }
            log.warn("Attempt {}: another attempt completed first", attemptId);
            attempts.writeEnd(
                    new AttemptStore.End(
                            attemptId,
                            p.id(),
                            OffboardingResult.INTERRUPTED,
                            counts.status(),
                            finishedAt,
                            counts.revoked(),
                            counts.failedRevocations(),
                            counts.disabledUserIds(),
                            counts.failedAccounts(),
                            false,
                            InterruptionReason.ANOTHER_ATTEMPT_COMPLETED),
                    OutboxStore.Release.drop(attemptId));
        }
        return recorded(p.id(), attemptId);
    }

    /** Sets OFFBOARDING; on failure reads the status back (A38). */
    private void markOffboarding(UUID participantId, UUID attemptId, Deadline call) {
        WriteOutcome outcome = identityProvider.setStatus(participantId, ParticipantStatus.OFFBOARDING, call);
        if (outcome == WriteOutcome.DONE) {
            return;
        }
        ParticipantStatus readBack;
        try {
            readBack = identityProvider.status(participantId, call);
        } catch (NeighbourUnavailableException e) {
            log.warn("Attempt {}: the Offboarding mark failed and the status could not be read back", attemptId);
            throw ApiProblem.unavailable("The Identity Provider could not be reached.", e);
        }
        if (readBack == ParticipantStatus.OFFBOARDING) {
            return;
        }
        log.warn("Attempt {}: the Offboarding mark failed ({}); status read back {}", attemptId, outcome, readBack);
        try {
            attempts.writeVoid(attemptId, participantId, domainClock.instant());
        } catch (StoreUnavailableException e) {
            log.warn("Attempt {}: the void closure could not be written; the recovery job closes it", attemptId);
        }
        throw ApiProblem.unavailable("The Identity Provider did not accept the Offboarding mark.", null);
    }

    private AttemptRecord recorded(UUID participantId, UUID attemptId) {
        AttemptRecord record = attempts.find(participantId, attemptId)
                .orElseThrow(() -> new StoreUnavailableException("The attempt record could not be read back", null));
        metrics.attempt(record.result());
        attemptLogger.recorded(record);
        return record;
    }

    static <T> Supplier<T> memo(Supplier<T> supplier) {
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
}
