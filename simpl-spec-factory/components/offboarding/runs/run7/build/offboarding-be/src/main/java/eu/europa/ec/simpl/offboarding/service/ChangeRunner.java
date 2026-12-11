package eu.europa.ec.simpl.offboarding.service;

import eu.europa.ec.simpl.offboarding.domain.Credential;
import eu.europa.ec.simpl.offboarding.domain.Enums.CredentialStatus;
import eu.europa.ec.simpl.offboarding.domain.Enums.ParticipantStatus;
import eu.europa.ec.simpl.offboarding.domain.Enums.Result;
import eu.europa.ec.simpl.offboarding.domain.OffboardingException;
import eu.europa.ec.simpl.offboarding.domain.OffboardingRecord;
import eu.europa.ec.simpl.offboarding.domain.ProblemType;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * The change steps after passed checks (AD-03, AD-23, AD-21, decision 8): start entry, Offboarding mark (read back on
 * failure), suspension of every VALID credential, revocation of every VALID or SUSPENDED one, the recorded Tier 1
 * accounts, OFFBOARDED, end entry and e-mail.
 */
@Slf4j
@RequiredArgsConstructor
public class ChangeRunner {
    private final Ports.IdentityProvider identityProvider;
    private final Ports.Onboarding onboarding;
    private final Ports.UsersRoles usersRoles;
    private final Ports.Tokens tokens;
    private final Stores.Attempts attempts;
    private final Retrier retrier;
    private final AttemptRecorder recorder;

    private enum Mark {
        DONE,
        STILL_ACTIVE,
        UNKNOWN
    }

    public OffboardingRecord run(Attempt attempt, Operator operator, Deadline call) {
        recorder.writeStart(attempt);
        Mark mark;
        try {
            mark = attempt.participant().status() == ParticipantStatus.ACTIVE ? mark(attempt, call) : Mark.DONE;
        } catch (RuntimeException e) {
            recorder.closeVoid(attempt);
            throw new OffboardingException(ProblemType.INTERNAL_ERROR, "An unexpected error occurred", e);
        }
        if (mark == Mark.STILL_ACTIVE) {
            recorder.closeVoid(attempt);
            throw unavailable("The Identity Provider did not set the participant to OFFBOARDING");
        }
        if (mark == Mark.UNKNOWN) {
            throw unavailable("The status of the participant could not be read back");
        }
        Counts counts = new Counts();
        boolean offboarded = false;
        try {
            offboarded = changeSteps(attempt, operator, call, counts);
        } catch (StoreUnavailableException e) {
            throw e;
        } catch (RuntimeException e) {
            log.error("attempt {}: unexpected error after the Offboarding mark", attempt.id(), e);
        }
        Result result = offboarded ? (attempt.forced() != null ? Result.FORCED : Result.COMPLETED) : Result.INTERRUPTED;
        return recorder.finish(
                attempt, result, counts, offboarded ? ParticipantStatus.OFFBOARDED : ParticipantStatus.OFFBOARDING);
    }

    private Mark mark(Attempt attempt, Deadline call) {
        UUID id = attempt.participant().id();
        try {
            retrier.run(() -> identityProvider.setStatus(id, ParticipantStatus.OFFBOARDING, call), call);
            return Mark.DONE;
        } catch (NeighbourException e) {
            log.warn(
                    "attempt {}: setting OFFBOARDING failed ({}); reading the status back",
                    attempt.id(),
                    e.getMessage());
        }
        try {
            ParticipantStatus status = retrier.call(() -> identityProvider.getStatus(id, call), call);
            return status == ParticipantStatus.ACTIVE ? Mark.STILL_ACTIVE : Mark.DONE;
        } catch (NeighbourException e) {
            log.warn("attempt {}: read-back of the status failed: {}", attempt.id(), e.getMessage());
            return Mark.UNKNOWN;
        }
    }

    private boolean changeSteps(Attempt attempt, Operator operator, Deadline call, Counts counts) {
        String token = tokens.exchange(operator.token());
        revokeAll(attempt, token, call, counts);
        if (counts.failedRevocations > 0 || call.passed()) {
            return false;
        }
        disableAccounts(attempt, operator, call, counts);
        if (counts.failedAccounts > 0 || counts.accountsUnread || call.passed()) {
            return false;
        }
        try {
            attempts.ping();
        } catch (RuntimeException e) {
            throw new StoreUnavailableException("the store was lost before OFFBOARDED", e);
        }
        return setOffboarded(attempt, call);
    }

    /** All suspensions before the first revocation (D130); VALID read once, then SUSPENDED (D149). */
    void revokeAll(Attempt attempt, String token, Deadline call, Counts counts) {
        UUID id = attempt.participant().id();
        List<Credential> valid = listAll(id, CredentialStatus.VALID, token, call);
        String suspendReason = "Off-boarding attempt " + attempt.id() + ": suspended after the Offboarding mark";
        for (Credential credential : valid) {
            try {
                retrier.run(
                        () -> identityProvider.updateCredential(
                                credential.credentialId(), CredentialStatus.SUSPENDED, suspendReason, token, call),
                        call);
            } catch (NeighbourException e) {
                log.warn(
                        "attempt {}: suspension of credential {} failed: {}",
                        attempt.id(),
                        credential.credentialId(),
                        e.getMessage());
            }
        }
        Set<String> toRevoke = new LinkedHashSet<>();
        listAll(id, CredentialStatus.SUSPENDED, token, call).forEach(c -> toRevoke.add(c.credentialId()));
        valid.forEach(c -> toRevoke.add(c.credentialId()));
        for (String credentialId : toRevoke) {
            revokeOne(attempt, credentialId, token, call, counts);
        }
    }

    private List<Credential> listAll(UUID participantId, CredentialStatus status, String token, Deadline call) {
        return retrier.call(() -> identityProvider.listCredentials(participantId, status, token, call), call);
    }

    private void revokeOne(Attempt attempt, String credentialId, String token, Deadline call, Counts counts) {
        if (call.passed()) {
            counts.failedRevocations++;
            log.warn("attempt {}: credential {} not revoked: call deadline reached", attempt.id(), credentialId);
            return;
        }
        CredentialStatus status;
        try {
            status = retrier.call(() -> identityProvider.readCredential(credentialId, token, call), call);
        } catch (NeighbourException e) {
            counts.failedRevocations++;
            log.warn("attempt {}: credential {} could not be read: {}", attempt.id(), credentialId, e.getMessage());
            return;
        }
        if (status == CredentialStatus.REVOKED) {
            return;
        }
        String reason = "Off-boarding attempt " + attempt.id() + ": revoked";
        try {
            retrier.run(
                    () -> identityProvider.updateCredential(
                            credentialId, CredentialStatus.REVOKED, reason, token, call),
                    call);
            counts.revokedCredentials++;
        } catch (NeighbourException e) {
            counts.failedRevocations++;
            log.warn("attempt {}: revocation of credential {} failed: {}", attempt.id(), credentialId, e.getMessage());
        }
    }

    /** Exactly the Tier 1 user ids Onboarding recorded (AD-21); each is tried. */
    void disableAccounts(Attempt attempt, Operator operator, Deadline call, Counts counts) {
        List<String> userIds;
        try {
            userIds = retrier.call(
                    () -> onboarding.tier1UserIds(attempt.participant().id(), call), call);
        } catch (NeighbourException e) {
            counts.accountsUnread = true;
            log.warn("attempt {}: the recorded Tier 1 accounts could not be read: {}", attempt.id(), e.getMessage());
            return;
        }
        for (String userId : new LinkedHashSet<>(userIds)) {
            if (counts.disabledUserIds.size() >= 100 || call.passed()) {
                counts.failedAccounts++;
                log.warn("attempt {}: Tier 1 account {} not disabled: limit or deadline", attempt.id(), userId);
                continue;
            }
            disableOne(attempt, userId, operator.subject(), call, counts);
        }
    }

    private void disableOne(Attempt attempt, String userId, String operatorId, Deadline call, Counts counts) {
        try {
            Optional<Map<String, Object>> user = retrier.call(() -> usersRoles.getUser(userId, operatorId, call), call);
            if (user.isEmpty() || Boolean.FALSE.equals(user.get().get("enabled"))) {
                return;
            }
            Map<String, Object> update = UserUpdate.disabled(user.get());
            retrier.run(() -> usersRoles.putUser(userId, update, operatorId, call), call);
            counts.disabledUserIds.add(userId);
        } catch (NeighbourException e) {
            counts.failedAccounts++;
            log.warn("attempt {}: Tier 1 account {} could not be disabled: {}", attempt.id(), userId, e.getMessage());
        }
    }

    private boolean setOffboarded(Attempt attempt, Deadline call) {
        UUID id = attempt.participant().id();
        try {
            retrier.run(() -> identityProvider.setStatus(id, ParticipantStatus.OFFBOARDED, call), call);
            return true;
        } catch (NeighbourException e) {
            log.warn("attempt {}: setting OFFBOARDED failed: {}", attempt.id(), e.getMessage());
        }
        try {
            return retrier.call(() -> identityProvider.getStatus(id, call), call) == ParticipantStatus.OFFBOARDED;
        } catch (NeighbourException e) {
            return false;
        }
    }

    private static OffboardingException unavailable(String detail) {
        return new OffboardingException(ProblemType.DEPENDENCY_UNAVAILABLE, detail);
    }
}
