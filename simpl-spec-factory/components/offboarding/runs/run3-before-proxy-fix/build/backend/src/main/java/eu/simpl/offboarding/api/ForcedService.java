package eu.simpl.offboarding.api;

import eu.simpl.offboarding.api.OffboardingService.Operator;
import eu.simpl.offboarding.config.AppClock;
import eu.simpl.offboarding.config.OffboardingProperties;
import eu.simpl.offboarding.domain.Model;
import eu.simpl.offboarding.domain.Model.ForcedSummary;
import eu.simpl.offboarding.domain.Model.Participant;
import eu.simpl.offboarding.domain.Model.ParticipantStatus;
import eu.simpl.offboarding.domain.Model.RequestState;
import eu.simpl.offboarding.domain.WorkingDayExpiry;
import eu.simpl.offboarding.store.Attempt;
import eu.simpl.offboarding.store.ForcedRequest;
import eu.simpl.offboarding.store.Store;
import eu.simpl.offboarding.web.ApiException;
import eu.simpl.offboarding.web.ProblemType;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

import static eu.simpl.offboarding.api.OffboardingService.db;

/** Forced off-boarding with four eyes (AD-20, F1 to F4, A29, A30, A36). */
@Service
public class ForcedService {
    private final OffboardingService offboarding;
    private final Store store;
    private final AppClock clock;
    private final OffboardingProperties props;

    public ForcedService(OffboardingService offboarding, Store store, AppClock clock, OffboardingProperties props) {
        this.offboarding = offboarding;
        this.store = store;
        this.clock = clock;
        this.props = props;
    }

    public ForcedRequest create(String pid, String reason, Operator op) {
        Participant p = offboarding.readParticipant(pid);
        Instant now = clock.now();
        requireActive(p);
        db(() -> store.expire(pid, now));
        Attempt latest = db(() -> store.latestAttempt(pid)).orElse(null);
        if (latest == null || !Model.forceable(latest.result(), latest.checks())) {
            throw ApiException.invalidState("Only an attempt stopped by checks that could not be performed can be forced");
        }
        if (db(() -> store.pendingExists(pid))) {
            throw ApiException.inUse("A forced off-boarding request for this participant is already pending");
        }
        if (db(() -> store.locked(pid))) {
            throw ApiException.inUse("An off-boarding of this participant is already running");
        }
        ForcedRequest r = new ForcedRequest(UUID.randomUUID().toString(), pid, RequestState.PENDING, reason,
                latest.id(), op.userId(), now, expiry(now), null, null, null);
        try {
            db(() -> {
                store.insertRequest(r);
                return null;
            });
        } catch (DuplicateKeyException e) {
            throw ApiException.inUse("A forced off-boarding request for this participant is already pending");
        }
        return r;
    }

    Instant expiry(Instant now) {
        return WorkingDayExpiry.expiresAt(now, ZoneId.of(props.timeZone()), props.forcedRequestExpiryWorkingDays(),
                props.forcedRequestExpiry());
    }

    public List<ForcedRequest> list(String pid, List<RequestState> states) {
        offboarding.readParticipant(pid);
        db(() -> store.expire(pid, clock.now()));
        return db(() -> store.listRequests(pid, states));
    }

    public ForcedRequest cancel(String pid, String rid, Operator op) {
        offboarding.readParticipant(pid);
        ForcedRequest r = pendingRequest(pid, rid);
        if (!db(() -> store.cancelRequest(rid, op.userId()))) {
            throw ApiException.invalidState("The request is not pending");
        }
        return new ForcedRequest(r.id(), r.participantId(), RequestState.CANCELLED, r.reason(), r.basedOn(),
                r.requestedBy(), r.requestedAt(), r.expiresAt(), null, null, op.userId());
    }

    public Attempt confirm(String pid, String rid, Operator op) {
        Instant started = clock.now();
        Participant p = offboarding.readParticipant(pid);
        ForcedRequest r = pendingRequest(pid, rid);
        if (r.requestedBy().equals(op.userId())) {
            throw new ApiException(ProblemType.SAME_OPERATOR, "A second operator must confirm this request");
        }
        requireActive(p);
        String owner = offboarding.lock(pid, started);
        try {
            ForcedSummary summary = new ForcedSummary(r.id(), r.requestedBy(), op.userId(), r.reason());
            return offboarding.executeForced(p, op, summary, started, owner);
        } finally {
            offboarding.unlock(pid, owner);
        }
    }

    /** 404 for an unknown request; 409 invalidState when it is not PENDING (expired ones included, A30). */
    private ForcedRequest pendingRequest(String pid, String rid) {
        db(() -> store.expire(pid, clock.now()));
        ForcedRequest r = db(() -> store.findRequest(pid, rid))
                .orElseThrow(() -> ApiException.notFound("The forced off-boarding request does not exist"));
        if (r.state() != RequestState.PENDING || !r.expiresAt().isAfter(clock.now())) {
            throw ApiException.invalidState("The request is not pending");
        }
        return r;
    }

    private static void requireActive(Participant p) {
        OffboardingService.requireNotAuthority(p);
        if (p.status() != ParticipantStatus.ACTIVE) {
            throw ApiException.invalidState("The participant is not active");
        }
    }
}
