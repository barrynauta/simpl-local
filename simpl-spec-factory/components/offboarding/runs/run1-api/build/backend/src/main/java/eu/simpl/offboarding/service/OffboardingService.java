package eu.simpl.offboarding.service;

import eu.simpl.offboarding.client.Neighbours;
import eu.simpl.offboarding.client.Neighbours.Disable;
import eu.simpl.offboarding.client.Neighbours.ParticipantRead;
import eu.simpl.offboarding.client.TokenService;
import eu.simpl.offboarding.config.OffboardingProperties;
import eu.simpl.offboarding.domain.ApiException;
import eu.simpl.offboarding.domain.Domain.CheckOutcome;
import eu.simpl.offboarding.domain.Domain.CredentialStatus;
import eu.simpl.offboarding.domain.Domain.ForcedOffboardingRequest;
import eu.simpl.offboarding.domain.Domain.ForcedRequestSummary;
import eu.simpl.offboarding.domain.Domain.NotificationState;
import eu.simpl.offboarding.domain.Domain.Offboarding;
import eu.simpl.offboarding.domain.Domain.Outcome;
import eu.simpl.offboarding.domain.Domain.Participant;
import eu.simpl.offboarding.domain.Domain.ParticipantStatus;
import eu.simpl.offboarding.domain.Domain.RequestState;
import eu.simpl.offboarding.domain.Domain.Result;
import eu.simpl.offboarding.store.Store;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

/**
 * The off-boarding flow (AD-03): participant read, lock, checks, start entry, Offboarding mark, suspend, revoke,
 * Tier 1 accounts, Offboarded, end entry with the outbox release. Also runs the confirmed forced request (AD-20).
 */
@Service
public class OffboardingService {
    private static final Logger LOG = LoggerFactory.getLogger(OffboardingService.class);
    private static final Duration END_MARGIN = Duration.ofSeconds(2);

    /** The authenticated GA operator: user id (token subject) and the bearer token. */
    public record Caller(String userId, String token) {
    }

    private final Neighbours neighbours;
    private final TokenService tokens;
    private final CheckRunner checks;
    private final Store store;
    private final EmailRenderer email;
    private final OffboardingProperties p;
    private final ObjectMapper json;

    public OffboardingService(Neighbours neighbours, TokenService tokens, CheckRunner checks, Store store,
                              EmailRenderer email, OffboardingProperties p, ObjectMapper json) {
        this.neighbours = neighbours;
        this.tokens = tokens;
        this.checks = checks;
        this.store = store;
        this.email = email;
        this.p = p;
        this.json = json;
    }

    /** offboardParticipant. */
    public Offboarding offboard(UUID participantId, String reason, Caller caller) {
        Instant start = Instant.now();
        Participant participant = readForAttempt(participantId, start);
        return underLock(participant, reason, caller, null, start);
    }

    /** confirmForcedOffboardingRequest. */
    public Offboarding confirm(UUID participantId, UUID requestId, Caller caller) {
        Instant start = Instant.now();
        ForcedOffboardingRequest r = store.findRequest(participantId, requestId)
                .orElseThrow(() -> ApiException.notFound("No forced off-boarding request with this id."));
        if (r.requestedBy().equals(caller.userId())) {
            throw ApiException.sameOperator("The requester cannot confirm their own forced off-boarding request.");
        }
        if (r.state() != RequestState.PENDING || !r.expiresAt().isAfter(Instant.now())) {
            store.expireRequests(participantId);
            throw ApiException.invalidState("The forced off-boarding request is not pending.");
        }
        Participant participant = readForAttempt(participantId, start);
        if (participant.status() != ParticipantStatus.ACTIVE) {
            throw ApiException.invalidState("The participant is not ACTIVE.");
        }
        return underLock(participant, r.reason(), caller, r, start);
    }

    Participant readForAttempt(UUID participantId, Instant start) {
        ParticipantRead read = neighbours.readParticipant(participantId, p.callTimeout());
        if (read.notFound()) {
            throw ApiException.notFound("No participant with this id.");
        }
        if (read.failed()) {
            throw ApiException.unavailable("The Identity Provider could not be read.");
        }
        Participant participant = read.participant();
        if (Boolean.TRUE.equals(participant.isAuthority())) {
            throw ApiException.invalidState("The governance authority cannot be offboarded.");
        }
        if (participant.status() == ParticipantStatus.OFFBOARDED) {
            throw ApiException.invalidState("The participant is already OFFBOARDED.");
        }
        return participant;
    }

    private Offboarding underLock(Participant participant, String reason, Caller caller,
                                  ForcedOffboardingRequest forced, Instant start) {
        UUID lockToken = UUID.randomUUID();
        if (!store.takeLock(participant.id(), lockToken, p.lockTtl())) {
            throw ApiException.inUse("An off-boarding attempt for this participant is running.");
        }
        try {
            return execute(participant, reason, caller, forced, start, lockToken);
        } finally {
            try {
                store.releaseLock(participant.id(), lockToken);
            } catch (DataAccessException e) {
                LOG.warn("lock release failed; it expires by itself");
            }
        }
    }

    Offboarding execute(Participant participant, String reason, Caller caller, ForcedOffboardingRequest forced,
                        Instant start, UUID lockToken) {
        UUID id = UUID.randomUUID();
        Instant requestedAt = start.truncatedTo(ChronoUnit.MILLIS);
        Instant deadline = start.plus(p.callDeadline()).minus(END_MARGIN);
        ForcedRequestSummary summary = forced == null ? null
                : new ForcedRequestSummary(forced.id(), forced.requestedBy(), caller.userId(), forced.reason());
        String[] exchanged = new String[1];
        List<CheckOutcome> outcomes = List.of();
        boolean runChecks = forced != null || participant.status() == ParticipantStatus.ACTIVE
                || !store.hasPassedAttempt(participant.id());
        if (runChecks) {
            outcomes = runChecks(participant, caller, start, exchanged);
            boolean stop = outcomes.stream().anyMatch(c -> forced == null ? c.blocksNormal()
                    : c.outcome() == Outcome.FAILED);
            if (stop) {
                return stopped(id, participant, reason, caller, forced, summary, requestedAt, outcomes, lockToken);
            }
        }
        Offboarding startRecord = record(id, participant.id(), participant.status(), caller, requestedAt, null, reason,
                null, outcomes, new Counts(), NotificationState.NOT_APPLICABLE, false, summary);
        String recipient = participant.applicantEmail();
        store.tx().executeWithoutResult(s -> {
            store.insertEntry(id, participant.id(), "START", null, lockToken, startRecord);
            if (recipient != null) {
                store.holdEmail(id, participant.id(), recipient, EmailRenderer.clean(participant.organization()));
            }
            confirmRequest(forced, caller, id);
        });
        markOffboarding(participant, id);
        Counts counts = new Counts();
        boolean done;
        try {
            done = changeSteps(participant.id(), id, caller, exchanged[0], deadline, counts);
        } catch (RuntimeException e) {
            LOG.error("unexpected error after the Offboarding mark; attempt {} ends INTERRUPTED", id, e);
            done = false;
        }
        return finish(id, participant, reason, caller, summary, requestedAt, outcomes, counts, done,
                recipient != null, lockToken);
    }

    private List<CheckOutcome> runChecks(Participant participant, Caller caller, Instant start, String[] exchanged) {
        Boolean neverHeld = null;
        if (participant.agents() == null || participant.agents().isEmpty()) {
            exchanged[0] = tokens.exchange(caller.token());
            if (exchanged[0] != null) {
                neverHeld = neighbours.listCredentials(participant.id(), null, exchanged[0], p.callTimeout())
                        .map(List::isEmpty).orElse(null);
            }
        }
        return checks.run(participant, neverHeld, start.plus(p.checksDeadline()));
    }

    private Offboarding stopped(UUID id, Participant participant, String reason, Caller caller,
                                ForcedOffboardingRequest forced, ForcedRequestSummary summary, Instant requestedAt,
                                List<CheckOutcome> outcomes, UUID lockToken) {
        Offboarding rec = record(id, participant.id(), participant.status(), caller, requestedAt, Instant.now(),
                reason, Result.STOPPED, outcomes, new Counts(), NotificationState.NOT_APPLICABLE, false, summary);
        store.tx().executeWithoutResult(s -> {
            store.insertEntry(id, participant.id(), "END", Result.STOPPED.name(), lockToken, rec);
            confirmRequest(forced, caller, id);
        });
        logRecord(rec);
        return rec;
    }

    private void confirmRequest(ForcedOffboardingRequest forced, Caller caller, UUID offboardingId) {
        if (forced != null && !store.updateRequestState(forced.id(), RequestState.CONFIRMED, caller.userId(),
                offboardingId, null)) {
            throw ApiException.invalidState("The forced off-boarding request is not pending.");
        }
    }

    /** Sets OFFBOARDING; a failure is read back (M5): still ACTIVE means nothing changed and the answer is 503. */
    private void markOffboarding(Participant participant, UUID id) {
        if (participant.status() != ParticipantStatus.ACTIVE) {
            return;
        }
        try {
            if (neighbours.setStatus(participant.id(), ParticipantStatus.OFFBOARDING, p.callTimeout())) {
                return;
            }
            ParticipantRead back = neighbours.readParticipant(participant.id(), p.callTimeout());
            if (!back.failed() && !back.notFound() && back.participant().status() == ParticipantStatus.OFFBOARDING) {
                return;
            }
            if (!back.failed() && !back.notFound() && back.participant().status() == ParticipantStatus.ACTIVE) {
                voidStart(id, participant.id());
            }
            throw ApiException.unavailable("The participant could not be set to OFFBOARDING.");
        } catch (ApiException e) {
            throw e;
        } catch (RuntimeException e) {
            LOG.error("unexpected error before the Offboarding mark", e);
            voidStart(id, participant.id());
            throw new ApiException(500, "internalError", "An unexpected error occurred.");
        }
    }

    private void voidStart(UUID id, UUID participantId) {
        try {
            store.tx().executeWithoutResult(s -> {
                store.dropEmail(id);
                store.insertEntry(id, participantId, "VOID", null, null, java.util.Map.of());
            });
        } catch (DataAccessException e) {
            LOG.warn("start entry {} could not be closed as void; the recovery job will close it", id);
        }
    }

    /** Suspend, revoke, Tier 1 accounts, Offboarded (AD-03, AD-05, AD-21, AD-23, decision 8). */
    boolean changeSteps(UUID pid, UUID id, Caller caller, String exchangedToken, Instant deadline, Counts c) {
        String token = exchangedToken != null ? exchangedToken : tokens.exchange(caller.token());
        if (token == null) {
            return false;
        }
        Optional<List<String>> valid = neighbours.listCredentials(pid, CredentialStatus.VALID, token, left(deadline));
        Optional<List<String>> suspended = valid.isEmpty() ? Optional.empty()
                : neighbours.listCredentials(pid, CredentialStatus.SUSPENDED, token, left(deadline));
        if (valid.isEmpty() || suspended.isEmpty()) {
            return false;
        }
        for (String cid : valid.get()) {
            if (past(deadline)) {
                return false;
            }
            neighbours.patchCredential(cid, CredentialStatus.SUSPENDED,
                    "Off-boarding attempt " + id + ": suspended after the Offboarding mark", token, left(deadline));
        }
        Set<String> toRevoke = new LinkedHashSet<>(valid.get());
        toRevoke.addAll(suspended.get());
        for (String cid : toRevoke) {
            if (past(deadline)) {
                return false;
            }
            revoke(cid, id, token, deadline, c);
        }
        if (c.failedRevocations > 0) {
            return false;
        }
        return accounts(pid, caller, deadline, c) && markOffboarded(pid, deadline);
    }

    private void revoke(String cid, UUID id, String token, Instant deadline, Counts c) {
        if (neighbours.patchCredential(cid, CredentialStatus.REVOKED, "Off-boarding attempt " + id + ": revoked",
                token, left(deadline)).ok()) {
            c.revokedCredentials++;
            return;
        }
        Optional<CredentialStatus> now = past(deadline) ? Optional.empty()
                : neighbours.credentialStatus(cid, token, left(deadline));
        if (now.isEmpty() || (now.get() != CredentialStatus.REVOKED && now.get() != CredentialStatus.EXPIRED)) {
            c.failedRevocations++;
        }
    }

    private boolean accounts(UUID pid, Caller caller, Instant deadline, Counts c) {
        if (past(deadline)) {
            return false;
        }
        Optional<List<String>> users = neighbours.tier1Users(pid, left(deadline));
        if (users.isEmpty()) {
            return false;
        }
        for (String u : new LinkedHashSet<>(users.get())) {
            if (past(deadline)) {
                return false;
            }
            Disable d = neighbours.disableUser(u, caller.userId(), left(deadline));
            if (d == Disable.DISABLED) {
                c.disabledUserIds.add(u);
            } else if (d == Disable.FAILED) {
                c.failedAccounts++;
            }
        }
        return c.failedAccounts == 0;
    }

    private boolean markOffboarded(UUID pid, Instant deadline) {
        if (past(deadline)) {
            return false;
        }
        if (neighbours.setStatus(pid, ParticipantStatus.OFFBOARDED, left(deadline))) {
            return true;
        }
        ParticipantRead back = neighbours.readParticipant(pid, left(deadline));
        return !back.failed() && !back.notFound() && back.participant().status() == ParticipantStatus.OFFBOARDED;
    }

    private Offboarding finish(UUID id, Participant participant, String reason, Caller caller,
                               ForcedRequestSummary summary, Instant requestedAt, List<CheckOutcome> outcomes,
                               Counts counts, boolean done, boolean hasAddress, UUID lockToken) {
        Result result = !done ? Result.INTERRUPTED : summary != null ? Result.FORCED : Result.COMPLETED;
        NotificationState n = !done ? NotificationState.NOT_APPLICABLE
                : hasAddress ? NotificationState.QUEUED : NotificationState.NO_ADDRESS;
        Instant finishedAt = Instant.now().truncatedTo(ChronoUnit.MILLIS);
        Offboarding rec = record(id, participant.id(), done ? ParticipantStatus.OFFBOARDED
                : ParticipantStatus.OFFBOARDING, caller, requestedAt, finishedAt, reason, result, outcomes, counts, n,
                false, summary);
        try {
            writeEnd(rec, participant, lockToken);
        } catch (DuplicateKeyException e) {
            LOG.warn("attempt {} found another successful end entry for the participant; recorded INTERRUPTED", id);
            rec = record(id, participant.id(), ParticipantStatus.OFFBOARDED, caller, requestedAt, finishedAt, reason,
                    Result.INTERRUPTED, outcomes, counts, NotificationState.NOT_APPLICABLE, false, summary);
            writeEnd(rec, participant, lockToken);
        } catch (DataAccessException e) {
            LOG.error("end entry of attempt {} could not be written; the recovery job closes it", id);
        }
        logRecord(rec);
        return rec;
    }

    private void writeEnd(Offboarding rec, Participant participant, UUID lockToken) {
        boolean release = rec.result() == Result.COMPLETED || rec.result() == Result.FORCED;
        store.tx().executeWithoutResult(s -> {
            store.insertEntry(rec.id(), rec.participantId(), "END", rec.result().name(), lockToken, rec);
            if (release && rec.notification() == NotificationState.QUEUED) {
                EmailRenderer.Email e = email.render(participant.organization(), participant.id(), rec.id(),
                        rec.finishedAt());
                store.releaseEmail(rec.id(), e.subject(), e.message());
            } else {
                store.dropEmail(rec.id());
            }
        });
    }

    static Offboarding record(UUID id, UUID pid, ParticipantStatus status, Caller caller, Instant requestedAt,
                              Instant finishedAt, String reason, Result result, List<CheckOutcome> outcomes, Counts c,
                              NotificationState n, boolean recovered, ForcedRequestSummary summary) {
        return new Offboarding(id, pid, status, caller.userId(), requestedAt, finishedAt, reason, result, outcomes,
                c.revokedCredentials, c.failedRevocations, c.disabledUserIds.size(), List.copyOf(c.disabledUserIds),
                c.failedAccounts, n, recovered, summary);
    }

    void logRecord(Offboarding rec) {
        LOG.atInfo().addKeyValue("offboarding", json.writeValueAsString(rec))
                .addKeyValue("participantId", rec.participantId().toString())
                .addKeyValue("result", rec.result().name())
                .log("off-boarding attempt ended");
    }

    private Duration left(Instant deadline) {
        Duration d = Duration.between(Instant.now(), deadline);
        if (d.compareTo(p.callTimeout()) > 0) {
            return p.callTimeout();
        }
        return d.isNegative() || d.isZero() ? Duration.ofMillis(1) : d;
    }

    private static boolean past(Instant deadline) {
        return !Instant.now().isBefore(deadline);
    }

    /** Exact counts of the change steps. */
    static final class Counts {
        int revokedCredentials;
        int failedRevocations;
        int failedAccounts;
        final List<String> disabledUserIds = new ArrayList<>();
    }
}
