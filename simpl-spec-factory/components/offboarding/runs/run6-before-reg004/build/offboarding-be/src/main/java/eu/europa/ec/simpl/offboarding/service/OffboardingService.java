package eu.europa.ec.simpl.offboarding.service;

import eu.europa.ec.simpl.offboarding.client.CallContext;
import eu.europa.ec.simpl.offboarding.client.CallFailure;
import eu.europa.ec.simpl.offboarding.client.Neighbours;
import eu.europa.ec.simpl.offboarding.client.TokenProvider;
import eu.europa.ec.simpl.offboarding.config.OffboardingProperties;
import eu.europa.ec.simpl.offboarding.domain.CheckEvaluator;
import eu.europa.ec.simpl.offboarding.domain.DomainClock;
import eu.europa.ec.simpl.offboarding.domain.EmailRenderer;
import eu.europa.ec.simpl.offboarding.domain.Model.CheckOutcome;
import eu.europa.ec.simpl.offboarding.domain.Model.Counts;
import eu.europa.ec.simpl.offboarding.domain.Model.Participant;
import eu.europa.ec.simpl.offboarding.domain.Model.ParticipantStatus;
import eu.europa.ec.simpl.offboarding.domain.Model.Result;
import eu.europa.ec.simpl.offboarding.store.Store;
import eu.europa.ec.simpl.offboarding.web.ApiException;
import eu.europa.ec.simpl.offboarding.web.ProblemType;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DuplicateKeyException;

/**
 * The off-boarding flow (BP-OB, AD-03, AD-04, AD-16, AD-20 to AD-24): order of D5/M5, checks, start entry, Offboarding
 * mark, suspension, revocation, Tier 1 accounts, Offboarded, end entry with the e-mail released.
 */
public class OffboardingService {
    private static final Logger LOG = LogManager.getLogger(OffboardingService.class);
    public static final String ANOTHER_COMPLETED = "ANOTHER_ATTEMPT_COMPLETED";
    private final Neighbours neighbours;
    private final CheckRunner checks;
    private final TokenProvider tokens;
    private final Store store;
    private final DomainClock clock;
    private final OffboardingProperties props;
    private final AttemptLog attemptLog;

    public OffboardingService(
            Neighbours neighbours,
            CheckRunner checks,
            TokenProvider tokens,
            Store store,
            DomainClock clock,
            OffboardingProperties props,
            AttemptLog attemptLog) {
        this.neighbours = neighbours;
        this.checks = checks;
        this.tokens = tokens;
        this.store = store;
        this.clock = clock;
        this.props = props;
        this.attemptLog = attemptLog;
    }

    /** What a confirmation adds to the flow (AD-20). */
    public record Forced(UUID requestId, String requestedBy, String reason) {}

    /** Reads P at the Identity Provider: 404 when unknown, 503 when it cannot be read (C8, M5, OFFB-9/AC13). */
    public Participant readParticipant(String participantId, CallContext ctx) {
        try {
            Neighbours.Read<Participant> r = neighbours.participant(participantId, ctx);
            if (r.notFound()) {
                throw new ApiException(ProblemType.RESOURCE_NOT_FOUND, "The participant does not exist");
            }
            return r.value();
        } catch (CallFailure | Neighbours.BadAnswer e) {
            LOG.warn("participant read failed: {}", e.getMessage());
            throw new ApiException(ProblemType.DEPENDENCY_UNAVAILABLE, "A dependency is unavailable");
        }
    }

    /** offboardParticipant. */
    public OffboardingView offboard(String participantId, String reason, String operatorId, CallContext ctx) {
        Participant p = readParticipant(participantId, ctx);
        if (p.status() == ParticipantStatus.OFFBOARDED) {
            throw new ApiException(ProblemType.INVALID_STATE, "The participant is already offboarded");
        }
        if (p.isAuthority()) {
            throw new ApiException(ProblemType.INVALID_STATE, "The governance authority cannot be offboarded");
        }
        UUID owner = UUID.randomUUID();
        if (!store.lock(participantId, owner, props.lockTtl())) {
            throw new ApiException(
                    ProblemType.RESOURCE_IN_USE, "An off-boarding of this participant is already running");
        }
        try {
            boolean skipChecks =
                    p.status() == ParticipantStatus.OFFBOARDING && store.mayRepeatWithoutChecks(participantId);
            return run(p, reason, operatorId, ctx, skipChecks, null);
        } finally {
            unlock(participantId, owner);
        }
    }

    /** The confirmation of a forced request, after its own checks (OFFB-26). The caller holds the lock. */
    public OffboardingView runForced(Participant p, Forced forced, String confirmer, CallContext ctx) {
        return run(p, forced.reason(), confirmer, ctx, false, forced);
    }

    public void unlock(String participantId, UUID owner) {
        try {
            store.unlock(participantId, owner);
        } catch (DataAccessException e) {
            LOG.warn("lock release failed; it expires by itself");
        }
    }

    private OffboardingView run(
            Participant p, String reason, String operatorId, CallContext ctx, boolean skipChecks, Forced forced) {
        Instant requestedAt = clock.now();
        UUID id = UUID.randomUUID();
        List<CheckOutcome> outcomes = skipChecks
                ? List.of()
                : checks.run(
                        p,
                        ctx.withDeadline(
                                Instant.now().plus(props.checksDeadline()).isBefore(ctx.deadline())
                                        ? Instant.now().plus(props.checksDeadline())
                                        : ctx.deadline()));
        boolean stop = forced == null ? CheckEvaluator.stops(outcomes) : CheckEvaluator.stopsForced(outcomes);
        Store.Start start = new Store.Start(
                id,
                p.id(),
                operatorId,
                requestedAt,
                reason,
                outcomes,
                !stop,
                forced == null ? null : forced.requestId(),
                forced == null ? null : forced.requestedBy(),
                forced == null ? null : operatorId);
        if (stop) {
            Store.End end = new Store.End(
                    id,
                    p.id(),
                    false,
                    Result.STOPPED.name(),
                    p.status().name(),
                    clock.now(),
                    Counts.zero(),
                    false,
                    null);
            store.writeStopped(start, end, props.lockTtl(), forced == null ? null : forced.requestId(), operatorId);
            return logged(new Store.Attempt(start, end, null), ctx);
        }
        store.writeStart(
                start,
                props.lockTtl(),
                p.applicantEmail(),
                EmailRenderer.clean(p.organization()),
                ctx.correlationId(),
                ctx.traceparent(),
                forced == null ? null : forced.requestId(),
                operatorId);
        // ----- change phase: before the mark, a failure answers 503 and nothing changed (M5)
        if (p.status() == ParticipantStatus.ACTIVE) {
            MarkOutcome mark = mark(p.id(), ctx);
            if (mark == MarkOutcome.STILL_ACTIVE) {
                Store.End end = new Store.End(
                        id,
                        p.id(),
                        true,
                        null,
                        ParticipantStatus.ACTIVE.name(),
                        clock.now(),
                        Counts.zero(),
                        false,
                        null);
                store.writeEnd(end, null, null);
                throw new ApiException(ProblemType.DEPENDENCY_UNAVAILABLE, "A dependency is unavailable");
            }
            if (mark == MarkOutcome.UNKNOWN) {
                throw new ApiException(ProblemType.DEPENDENCY_UNAVAILABLE, "A dependency is unavailable");
            }
        }
        // ----- after the mark every error ends the attempt INTERRUPTED (C9)
        Changes changes = new Changes();
        ParticipantStatus finalStatus = ParticipantStatus.OFFBOARDING;
        try {
            finalStatus = changes(p, id, operatorId, ctx, changes);
        } catch (RuntimeException e) {
            LOG.error("unexpected error after the Offboarding mark", e);
        }
        boolean done = finalStatus == ParticipantStatus.OFFBOARDED;
        Result result = done ? (forced != null ? Result.FORCED : Result.COMPLETED) : Result.INTERRUPTED;
        return finish(start, p, result, finalStatus, changes.counts(), false, ctx);
    }

    private enum MarkOutcome {
        MARKED,
        STILL_ACTIVE,
        UNKNOWN
    }

    /** PUT OFFBOARDING; on a failed answer the status is read back before going on (M5, OFFB-3/AC9, AC11, AC15). */
    private MarkOutcome mark(String participantId, CallContext ctx) {
        try {
            int status = neighbours.setStatus(participantId, ParticipantStatus.OFFBOARDING, ctx);
            if (status == 200 || status == 204) {
                return MarkOutcome.MARKED;
            }
        } catch (CallFailure e) {
            LOG.warn("setting OFFBOARDING failed: {}", e.kind());
        }
        try {
            ParticipantStatus back = neighbours.status(participantId, ctx);
            return back == ParticipantStatus.ACTIVE ? MarkOutcome.STILL_ACTIVE : MarkOutcome.MARKED;
        } catch (CallFailure | Neighbours.BadAnswer e) {
            LOG.warn("status read-back failed; the recovery job closes the attempt");
            return MarkOutcome.UNKNOWN;
        }
    }

    static final class Changes {
        int revoked;
        int failedRevocations;
        final List<String> disabled = new ArrayList<>();
        int failedAccounts;

        Counts counts() {
            return new Counts(revoked, failedRevocations, disabled.size(), List.copyOf(disabled), failedAccounts);
        }
    }

    /** Suspension, revocation, Tier 1 accounts and OFFBOARDED (AD-21, AD-23, decision 8, D130, D136, D149). */
    private ParticipantStatus changes(Participant p, UUID id, String operatorId, CallContext ctx, Changes c) {
        String exchanged;
        List<Neighbours.Credential> valid;
        try {
            exchanged = tokens.exchanged(ctx.operator());
            valid = neighbours.credentials(p.id(), "VALID", exchanged, ctx);
        } catch (CallFailure | Neighbours.BadAnswer e) {
            LOG.warn("VALID credential list could not be read: {} {}", e.getMessage(), String.valueOf(e.getCause()));
            c.failedRevocations++;
            return ParticipantStatus.OFFBOARDING;
        }
        String suspendReason = "Off-boarding attempt " + id + ": suspended after the Offboarding mark";
        for (Neighbours.Credential cred : valid) {
            try {
                int s = neighbours.updateCredential(cred.credentialId(), "SUSPENDED", suspendReason, exchanged, ctx);
                if (s != 200) {
                    c.failedRevocations++;
                }
            } catch (CallFailure e) {
                c.failedRevocations++;
            }
        }
        List<Neighbours.Credential> suspended;
        try {
            suspended = neighbours.credentials(p.id(), "SUSPENDED", exchanged, ctx);
        } catch (CallFailure | Neighbours.BadAnswer e) {
            LOG.warn("SUSPENDED credential list could not be read: {}", e.getMessage());
            c.failedRevocations++;
            return ParticipantStatus.OFFBOARDING;
        }
        String revokeReason = "Off-boarding attempt " + id + ": revoked";
        for (Neighbours.Credential cred : suspended) {
            try {
                String now = neighbours.credentialStatus(cred.credentialId(), exchanged, ctx);
                if ("REVOKED".equals(now)) {
                    continue;
                }
                int s = neighbours.updateCredential(cred.credentialId(), "REVOKED", revokeReason, exchanged, ctx);
                if (s == 200) {
                    c.revoked++;
                } else {
                    c.failedRevocations++;
                }
            } catch (CallFailure | Neighbours.BadAnswer e) {
                c.failedRevocations++;
            }
        }
        if (c.failedRevocations > 0) {
            return ParticipantStatus.OFFBOARDING;
        }
        List<String> userIds;
        try {
            userIds = neighbours.tier1Users(p.id(), ctx);
        } catch (CallFailure | Neighbours.BadAnswer e) {
            LOG.warn("recorded Tier 1 accounts could not be read: {}", e.getMessage());
            return ParticipantStatus.OFFBOARDING;
        }
        for (String userId : new java.util.LinkedHashSet<>(userIds)) {
            try {
                Neighbours.Read<Neighbours.User> u = neighbours.user(userId, operatorId, ctx);
                if (u.notFound() || !u.value().enabled()) {
                    continue;
                }
                int s = neighbours.disableUser(u.value(), operatorId, ctx);
                if (s >= 200 && s < 300) {
                    c.disabled.add(userId);
                } else {
                    c.failedAccounts++;
                }
            } catch (CallFailure | Neighbours.BadAnswer e) {
                c.failedAccounts++;
            }
        }
        if (c.failedAccounts > 0) {
            return ParticipantStatus.OFFBOARDING;
        }
        // OFFBOARDED only once the end entry and the outbox entry can be written (C9)
        store.probe();
        try {
            int s = neighbours.setStatus(p.id(), ParticipantStatus.OFFBOARDED, ctx);
            if (s == 200 || s == 204) {
                return ParticipantStatus.OFFBOARDED;
            }
        } catch (CallFailure e) {
            LOG.warn("setting OFFBOARDED failed: {}", e.kind());
        }
        try {
            return neighbours.status(p.id(), ctx) == ParticipantStatus.OFFBOARDED
                    ? ParticipantStatus.OFFBOARDED
                    : ParticipantStatus.OFFBOARDING;
        } catch (CallFailure | Neighbours.BadAnswer e) {
            return ParticipantStatus.OFFBOARDING;
        }
    }

    /** Writes the end entry; a store lost here answers 503 and the recovery job writes the record (A38). */
    OffboardingView finish(
            Store.Start start,
            Participant p,
            Result result,
            ParticipantStatus status,
            Counts counts,
            boolean recovered,
            CallContext ctx) {
        Instant finishedAt = clock.now();
        Store.End end = new Store.End(
                start.id(),
                start.participantId(),
                false,
                result.name(),
                status.name(),
                finishedAt,
                counts,
                recovered,
                null);
        try {
            EmailRenderer.Rendered mail = render(start, p.organization(), finishedAt);
            try {
                store.writeEnd(end, mail.subject(), mail.message());
            } catch (DuplicateKeyException e) {
                end = new Store.End(
                        start.id(),
                        start.participantId(),
                        false,
                        Result.INTERRUPTED.name(),
                        ParticipantStatus.OFFBOARDED.name(),
                        finishedAt,
                        counts,
                        recovered,
                        ANOTHER_COMPLETED);
                store.writeEnd(end, null, null);
                Store.Attempt a = store.attempt(start.id()).orElse(new Store.Attempt(start, end, null));
                OffboardingView v = OffboardingView.of(a);
                attemptLog.recorded(v, ctx.correlationId(), "another attempt completed first");
                return v;
            }
            Store.Attempt a = store.attempt(start.id()).orElse(new Store.Attempt(start, end, null));
            return logged(a, ctx);
        } catch (DataAccessException e) {
            LOG.error("end entry could not be written; the recovery job writes it", e);
            throw new ApiException(ProblemType.DEPENDENCY_UNAVAILABLE, "A dependency is unavailable");
        }
    }

    EmailRenderer.Rendered render(Store.Start start, String organization, Instant finishedAt) {
        return EmailRenderer.render(
                organization,
                start.participantId(),
                start.id().toString(),
                finishedAt,
                ZoneId.of(props.timeZone()),
                props.dataSpaceName(),
                props.authorityName(),
                props.authorityContact());
    }

    private OffboardingView logged(Store.Attempt a, CallContext ctx) {
        OffboardingView v = OffboardingView.of(a);
        attemptLog.recorded(v, ctx.correlationId(), null);
        return v;
    }

    /** Recovery of one attempt without an end entry (AD-24, OFFB-9/AC11, OFFB-3/AC15, REG-002). */
    public void recover(Store.OpenAttempt open, CallContext ctx) {
        Store.Start s = open.start();
        ParticipantStatus status;
        try {
            status = neighbours.status(s.participantId(), ctx);
        } catch (CallFailure | Neighbours.BadAnswer e) {
            LOG.warn("recovery: status of {} not readable, retried later", s.participantId());
            return;
        }
        if (store.ended(s.id())) {
            return;
        }
        if (status == ParticipantStatus.ACTIVE) {
            store.writeEnd(
                    new Store.End(
                            s.id(),
                            s.participantId(),
                            true,
                            null,
                            status.name(),
                            clock.now(),
                            Counts.zero(),
                            true,
                            null),
                    null,
                    null);
            LOG.info("recovery: start entry {} closed as void", s.id());
            return;
        }
        Result result = status == ParticipantStatus.OFFBOARDED
                ? (s.forcedRequestId() != null ? Result.FORCED : Result.COMPLETED)
                : Result.INTERRUPTED;
        Participant p = new Participant(
                s.participantId(), open.organization(), open.recipient(), false, status, java.util.Set.of(), List.of());
        finish(s, p, result, status, Counts.zero(), true, ctx);
    }
}
