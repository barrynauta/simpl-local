package eu.simpl.offboarding.api;

import eu.simpl.offboarding.client.Http;
import eu.simpl.offboarding.client.Neighbours;
import eu.simpl.offboarding.client.Tokens;
import eu.simpl.offboarding.config.AppClock;
import eu.simpl.offboarding.config.OffboardingProperties;
import eu.simpl.offboarding.domain.EmailRenderer;
import eu.simpl.offboarding.domain.Model;
import eu.simpl.offboarding.domain.Model.CheckOutcome;
import eu.simpl.offboarding.domain.Model.ForcedSummary;
import eu.simpl.offboarding.domain.Model.NotificationState;
import eu.simpl.offboarding.domain.Model.Participant;
import eu.simpl.offboarding.domain.Model.ParticipantStatus;
import eu.simpl.offboarding.domain.Model.Result;
import eu.simpl.offboarding.store.Attempt;
import eu.simpl.offboarding.store.Store;
import eu.simpl.offboarding.store.Store.End;
import eu.simpl.offboarding.store.Store.Start;
import eu.simpl.offboarding.web.ApiException;
import eu.simpl.offboarding.web.Filters;
import eu.simpl.offboarding.web.ProblemType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

/** The off-boarding of one participant (BP-OB, AD-03, AD-04, AD-16, AD-23, AD-24), forced or not. */
@Service
public class OffboardingService {
    private static final Logger LOG = LoggerFactory.getLogger(OffboardingService.class);
    private final Neighbours neighbours;
    private final Tokens tokens;
    private final Checks checks;
    private final Changes changes;
    private final Store store;
    private final AppClock clock;
    private final OffboardingProperties props;
    private final EmailRenderer email;
    private final RecordLog recordLog;

    public OffboardingService(Neighbours neighbours, Tokens tokens, Checks checks, Changes changes, Store store,
                              AppClock clock, OffboardingProperties props, EmailRenderer email, RecordLog recordLog) {
        this.neighbours = neighbours;
        this.tokens = tokens;
        this.checks = checks;
        this.changes = changes;
        this.store = store;
        this.clock = clock;
        this.props = props;
        this.email = email;
        this.recordLog = recordLog;
    }

    /** The GA operator who calls: token subject and the bearer token itself. */
    public record Operator(String userId, String token) {
    }

    /** One run: the participant as read, the operator, the reason, the forced request when confirmed. */
    record Run(Participant participant, Operator operator, String reason, Instant started, String lockOwner,
               ForcedSummary forced, boolean repeat) {
        String pid() {
            return participant.id();
        }

        Instant deadline(Duration callDeadline) {
            return started.plus(callDeadline);
        }
    }

    public Attempt offboard(String pid, String reason, Operator op) {
        Instant started = clock.now();
        Participant p = readParticipant(pid);
        if (p.status() == ParticipantStatus.OFFBOARDED) {
            throw ApiException.invalidState("The participant is already offboarded");
        }
        requireNotAuthority(p);
        String owner = lock(pid, started);
        try {
            boolean repeat = p.status() == ParticipantStatus.OFFBOARDING && db(() -> store.checksPassedBefore(pid));
            return execute(new Run(p, op, reason, started, owner, null, repeat), null);
        } finally {
            unlock(pid, owner);
        }
    }

    /** The confirmed forced off-boarding (F2, F4): the lock is already held by the caller. */
    Attempt executeForced(Participant p, Operator op, ForcedSummary forced, Instant started, String owner) {
        return execute(new Run(p, op, forced.reason(), started, owner, forced, false), forced.id());
    }

    private Attempt execute(Run r, String requestId) {
        String idpToken = exchange(r.operator());
        List<CheckOutcome> outcomes = r.repeat() ? List.of() : checks.run(r.participant(), idpToken, r.started());
        boolean stop = r.forced() == null ? Model.anyStops(outcomes) : Model.anyFailed(outcomes);
        String id = UUID.randomUUID().toString();
        Start start = new Start(id, r.pid(), r.operator().userId(), r.started(), r.reason(), outcomes, r.forced(),
                r.lockOwner(), r.participant().organization());
        if (stop) {
            return stopped(r, start, requestId);
        }
        db(() -> {
            if (requestId == null) {
                store.writeStart(start, r.participant().applicantEmail());
            } else {
                store.writeStartConfirming(start, r.participant().applicantEmail(), requestId);
            }
            return null;
        });
        return changes.run(r, start, idpToken, this);
    }

    private Attempt stopped(Run r, Start start, String requestId) {
        End end = new End(Result.STOPPED, r.participant().status(), clock.now(), 0, 0, List.of(), 0, false, null);
        db(() -> {
            store.writeStopped(start, end, requestId);
            return null;
        });
        return recordLog.log(attempt(start, end, NotificationState.NOT_APPLICABLE));
    }

    /** Writes the end entry; a second COMPLETED or FORCED for the participant becomes INTERRUPTED (A39). */
    Attempt finish(Start start, End end, Participant p) {
        boolean complete = end.result() == Result.COMPLETED || end.result() == Result.FORCED;
        EmailRenderer.Email mail = complete ? email.render(p.organization(), p.id(), start.id(), end.finishedAt())
                : null;
        boolean noAddress = p.applicantEmail() == null;
        boolean written = db(() -> store.writeEnd(start.id(), p.id(), end, mail == null ? null : mail.subject(),
                mail == null ? null : mail.message(), noAddress, Filters.correlationId()));
        if (!written) {
            End other = new End(Result.INTERRUPTED, ParticipantStatus.OFFBOARDED, end.finishedAt(), end.revoked(),
                    end.failedRevocations(), end.disabledUserIds(), end.failedAccounts(), end.recovered(),
                    "ANOTHER_ATTEMPT_COMPLETED");
            db(() -> store.writeEnd(start.id(), p.id(), other, null, null, true, Filters.correlationId()));
            return recordLog.log(attempt(start, other, NotificationState.NOT_APPLICABLE));
        }
        NotificationState n = !complete ? NotificationState.NOT_APPLICABLE
                : noAddress ? NotificationState.NO_ADDRESS : NotificationState.QUEUED;
        return recordLog.log(attempt(start, end, n));
    }

    static Attempt attempt(Start s, End e, NotificationState n) {
        return new Attempt(s.id(), s.participantId(), e.status(), s.requestedBy(), s.requestedAt(), e.finishedAt(),
                s.reason(), e.result(), s.checks(), e.revoked(), e.failedRevocations(), e.disabledUserIds(),
                e.failedAccounts(), n, e.recovered(), s.forced(), e.interruptionReason());
    }

    // ---- helpers shared with the forced requests ----

    Participant readParticipant(String pid) {
        try {
            Participant p = neighbours.getParticipant(pid, props.callTimeout());
            if (p == null) {
                throw ApiException.notFound("The participant does not exist");
            }
            return p;
        } catch (Http.NoAnswer e) {
            LOG.warn("Participant read failed: {}", e.getMessage());
            throw ApiException.unavailable("The Identity Provider is unavailable");
        }
    }

    static void requireNotAuthority(Participant p) {
        if (p.authority()) {
            throw ApiException.invalidState("The governance authority cannot be offboarded");
        }
    }

    String lock(String pid, Instant now) {
        String owner = UUID.randomUUID().toString();
        if (!db(() -> store.lock(pid, owner, Instant.now().plus(props.lockTtl())))) {
            throw new ApiException(ProblemType.RESOURCE_IN_USE, "An off-boarding of this participant is already running");
        }
        return owner;
    }

    void unlock(String pid, String owner) {
        try {
            store.unlock(pid, owner);
        } catch (DataAccessException e) {
            LOG.warn("Lock not released, it expires by itself: {}", e.getMessage());
        }
    }

    private String exchange(Operator op) {
        try {
            return tokens.exchange(op.token());
        } catch (Http.NoAnswer e) {
            LOG.warn("Token exchange failed: {}", e.getMessage());
            throw ApiException.unavailable("The token exchange is unavailable");
        }
    }

    /** Store calls: an unreachable store answers 503 (M5, A38). */
    static <T> T db(Supplier<T> call) {
        try {
            return call.get();
        } catch (org.springframework.dao.DuplicateKeyException e) {
            throw e;
        } catch (DataAccessException e) {
            LOG.warn("Store unavailable: {}", e.getMessage());
            throw ApiException.unavailable("The store of the Offboarding service is unavailable");
        }
    }
}
