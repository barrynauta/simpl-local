package eu.simpl.offboarding.api;

import eu.simpl.offboarding.api.OffboardingService.Run;
import eu.simpl.offboarding.client.Http;
import eu.simpl.offboarding.client.Http.Reply;
import eu.simpl.offboarding.client.Neighbours;
import eu.simpl.offboarding.config.AppClock;
import eu.simpl.offboarding.config.OffboardingProperties;
import eu.simpl.offboarding.domain.Model.Participant;
import eu.simpl.offboarding.domain.Model.ParticipantStatus;
import eu.simpl.offboarding.domain.Model.Result;
import eu.simpl.offboarding.store.Attempt;
import eu.simpl.offboarding.store.Store;
import eu.simpl.offboarding.store.Store.End;
import eu.simpl.offboarding.store.Store.Start;
import eu.simpl.offboarding.web.ApiException;
import eu.simpl.offboarding.web.ProblemType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * The change steps after the start entry (BP-OB.05): Offboarding mark, suspension (AD-23), revocation (decision 8,
 * A25), Tier 1 accounts (AD-21, M1), OFFBOARDED. After the mark every error ends the attempt INTERRUPTED (C9).
 */
@Component
public class Changes {
    private static final Logger LOG = LoggerFactory.getLogger(Changes.class);
    private final Neighbours neighbours;
    private final Store store;
    private final AppClock clock;
    private final OffboardingProperties props;

    public Changes(Neighbours neighbours, Store store, AppClock clock, OffboardingProperties props) {
        this.neighbours = neighbours;
        this.store = store;
        this.clock = clock;
        this.props = props;
    }

    /** Counts and flags of the running attempt. */
    static final class Progress {
        boolean marked;
        boolean failed;
        int revoked;
        int failedRevocations;
        int failedAccounts;
        final List<String> disabled = new ArrayList<>();
    }

    /** The whole-call deadline was reached (M6, A22). */
    static final class DeadlineReached extends RuntimeException {
        DeadlineReached() {
            super("The deadline of the call was reached");
        }
    }

    Attempt run(Run r, Start start, String idpToken, OffboardingService service) {
        Progress pr = new Progress();
        Instant deadline = r.deadline(props.callDeadline());
        try {
            mark(r, start, pr, deadline);
            Result result = steps(r, start, idpToken, pr, deadline);
            return service.finish(start, end(r, result, pr), r.participant());
        } catch (ApiException e) {
            throw e;
        } catch (RuntimeException e) {
            if (!pr.marked) {
                LOG.error("Unexpected error before the Offboarding mark", e);
                OffboardingService.db(() -> {
                    store.closeVoid(start.id(), r.pid(), clock.now());
                    return null;
                });
                throw new ApiException(ProblemType.INTERNAL_ERROR, "An unexpected error occurred");
            }
            LOG.warn("Attempt {} interrupted: {}", start.id(), e.toString());
            return service.finish(start, end(r, Result.INTERRUPTED, pr), r.participant());
        }
    }

    private Result steps(Run r, Start start, String token, Progress pr, Instant deadline) {
        revokeAll(r.pid(), start.id(), token, pr, deadline);
        if (pr.failed || pr.failedRevocations > 0) {
            return Result.INTERRUPTED;
        }
        disableAccounts(r, pr, deadline);
        if (pr.failed || pr.failedAccounts > 0) {
            return Result.INTERRUPTED;
        }
        if (!setStatus(r.pid(), ParticipantStatus.OFFBOARDED, deadline)) {
            return Result.INTERRUPTED;
        }
        return r.forced() == null ? Result.COMPLETED : Result.FORCED;
    }

    private End end(Run r, Result result, Progress pr) {
        ParticipantStatus status = result == Result.COMPLETED || result == Result.FORCED ? ParticipantStatus.OFFBOARDED
                : ParticipantStatus.OFFBOARDING;
        return new End(result, status, clock.now(), pr.revoked, pr.failedRevocations, List.copyOf(pr.disabled),
                pr.failedAccounts, false, null);
    }

    /** C8, M5, A38: a lost answer is read back; still ACTIVE gives 503 and a void entry; no read-back gives 503. */
    void mark(Run r, Start start, Progress pr, Instant deadline) {
        if (r.participant().status() == ParticipantStatus.OFFBOARDING) {
            pr.marked = true;
            return;
        }
        if (setStatus(r.pid(), ParticipantStatus.OFFBOARDING, deadline)) {
            pr.marked = true;
            return;
        }
        ParticipantStatus back = readBack(r.pid(), deadline);
        if (back == ParticipantStatus.OFFBOARDING) {
            pr.marked = true;
            return;
        }
        if (back == ParticipantStatus.ACTIVE) {
            OffboardingService.db(() -> {
                store.closeVoid(start.id(), r.pid(), clock.now());
                return null;
            });
        }
        throw ApiException.unavailable("The Identity Provider did not set the participant to OFFBOARDING");
    }

    /** True when the status is set, directly or as read back. */
    boolean setStatus(String pid, ParticipantStatus status, Instant deadline) {
        try {
            Reply reply = neighbours.putStatus(pid, status, left(deadline));
            if (reply.ok()) {
                return true;
            }
            if (reply.status() >= 400 && reply.status() < 500) {
                return false;
            }
        } catch (Http.NoAnswer e) {
            LOG.info("No answer to the status change {}: {}", status, e.getMessage());
        }
        return status == ParticipantStatus.OFFBOARDED && readBack(pid, deadline) == ParticipantStatus.OFFBOARDED;
    }

    private ParticipantStatus readBack(String pid, Instant deadline) {
        try {
            Participant p = neighbours.getParticipant(pid, left(deadline));
            return p == null ? null : p.status();
        } catch (Http.NoAnswer | DeadlineReached e) {
            return null;
        }
    }

    void revokeAll(String pid, String attemptId, String token, Progress pr, Instant deadline) {
        List<String> valid = neighbours.credentialIds(pid, "VALID", token, left(deadline));
        List<String> suspended = neighbours.credentialIds(pid, "SUSPENDED", token, left(deadline));
        if (valid == null || suspended == null) {
            pr.failed = true;
            return;
        }
        for (String id : valid) {
            patchQuietly(id, "SUSPENDED", "Off-boarding attempt " + attemptId + ": suspended after the Offboarding mark",
                    token, deadline);
        }
        Set<String> all = new LinkedHashSet<>(valid);
        all.addAll(suspended);
        for (String id : all) {
            revokeOne(id, attemptId, token, pr, deadline);
        }
    }

    private void patchQuietly(String id, String status, String reason, String token, Instant deadline) {
        try {
            neighbours.patchCredential(id, status, reason, token, left(deadline));
        } catch (Http.NoAnswer e) {
            LOG.info("Suspension of {} got no answer; the revocation covers it", id);
        }
    }

    private void revokeOne(String id, String attemptId, String token, Progress pr, Instant deadline) {
        try {
            if ("REVOKED".equals(neighbours.credentialStatus(id, token, left(deadline)))) {
                return;
            }
            Reply r = neighbours.patchCredential(id, "REVOKED", "Off-boarding attempt " + attemptId + ": revoked",
                    token, left(deadline));
            if (r.ok()) {
                pr.revoked++;
            } else {
                pr.failedRevocations++;
            }
        } catch (Http.NoAnswer e) {
            pr.failedRevocations++;
        }
    }

    void disableAccounts(Run r, Progress pr, Instant deadline) {
        List<String> ids;
        try {
            ids = neighbours.tier1Users(r.pid(), left(deadline));
        } catch (Http.NoAnswer e) {
            ids = null;
        }
        if (ids == null) {
            pr.failed = true;
            return;
        }
        for (String userId : ids) {
            disableOne(userId, r.operator().userId(), pr, deadline);
        }
    }

    private void disableOne(String userId, String operatorId, Progress pr, Instant deadline) {
        try {
            Reply got = neighbours.getUser(userId, operatorId, left(deadline));
            if (got.status() == 404) {
                return;
            }
            JsonNode user = got.body();
            if (got.status() != 200 || user == null || !user.isObject()) {
                pr.failedAccounts++;
                return;
            }
            if (user.has("enabled") && !user.get("enabled").asBoolean(true)) {
                return;
            }
            ObjectNode copy = ((ObjectNode) user).deepCopy();
            copy.put("enabled", false);
            Reply put = neighbours.putUser(userId, copy, operatorId, left(deadline));
            if (put.ok()) {
                pr.disabled.add(userId);
            } else if (put.status() != 404) {
                pr.failedAccounts++;
            }
        } catch (Http.NoAnswer e) {
            pr.failedAccounts++;
        }
    }

    private Duration left(Instant deadline) {
        Duration d = Duration.between(clock.now(), deadline);
        if (d.isNegative() || d.isZero()) {
            throw new DeadlineReached();
        }
        return d.compareTo(props.callTimeout()) < 0 ? d : props.callTimeout();
    }
}
