package eu.europa.ec.simpl.offboarding.service;

import eu.europa.ec.simpl.offboarding.client.IdentityProviderClient;
import eu.europa.ec.simpl.offboarding.client.IdentityProviderClient.Credential;
import eu.europa.ec.simpl.offboarding.client.IdentityProviderClient.WriteOutcome;
import eu.europa.ec.simpl.offboarding.client.NeighbourUnavailableException;
import eu.europa.ec.simpl.offboarding.client.OnboardingClient;
import eu.europa.ec.simpl.offboarding.client.UsersRolesClient;
import eu.europa.ec.simpl.offboarding.domain.Deadline;
import eu.europa.ec.simpl.offboarding.domain.ParticipantStatus;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import lombok.extern.log4j.Log4j2;
import org.springframework.stereotype.Component;
import tools.jackson.databind.node.ObjectNode;

/**
 * The change steps after the Offboarding mark (AD-05, AD-21, AD-23, D130, D136, D149, decision 8): suspend every
 * VALID credential, then revoke every VALID or SUSPENDED one (each tried), then disable the recorded Tier 1
 * accounts (each tried), then set OFFBOARDED. Any failure or the call deadline ends the attempt INTERRUPTED.
 */
@Log4j2
@Component
public class ChangeRunner {

    /** Counts of one attempt; exact (decision 8). */
    public static final class Counts {
        int revoked;
        int failedRevocations;
        final List<UUID> disabledUserIds = new ArrayList<>();
        int failedAccounts;
        boolean completed;
        ParticipantStatus status = ParticipantStatus.OFFBOARDING;

        public int revoked() {
            return revoked;
        }

        public int failedRevocations() {
            return failedRevocations;
        }

        public List<UUID> disabledUserIds() {
            return List.copyOf(disabledUserIds);
        }

        public int failedAccounts() {
            return failedAccounts;
        }

        public boolean completed() {
            return completed;
        }

        public ParticipantStatus status() {
            return status;
        }
    }

    private static final class DeadlineReached extends RuntimeException {
        DeadlineReached() {
            super("The deadline of the call was reached");
        }
    }

    private final IdentityProviderClient identityProvider;
    private final OnboardingClient onboarding;
    private final UsersRolesClient usersRoles;

    public ChangeRunner(
            IdentityProviderClient identityProvider, OnboardingClient onboarding, UsersRolesClient usersRoles) {
        this.identityProvider = identityProvider;
        this.onboarding = onboarding;
        this.usersRoles = usersRoles;
    }

    /** Runs the change steps; never throws: every error ends the attempt INTERRUPTED (C9). */
    public Counts run(UUID attemptId, UUID participantId, Operator operator, String token, Deadline deadline) {
        Counts counts = new Counts();
        try {
            revokeCredentials(attemptId, participantId, token, deadline, counts);
            if (counts.failedRevocations > 0) {
                log.warn(
                        "Attempt {}: {} revocations failed; accounts and OFFBOARDED skipped",
                        attemptId,
                        counts.failedRevocations);
                return counts;
            }
            if (!disableAccounts(participantId, operator, deadline, counts)) {
                return counts;
            }
            setOffboarded(participantId, deadline, counts);
        } catch (DeadlineReached e) {
            log.warn("Attempt {} interrupted: the deadline of the call was reached", attemptId);
        } catch (RuntimeException e) {
            log.error("Attempt {} interrupted by an unexpected error", attemptId, e);
        }
        return counts;
    }

    private void revokeCredentials(UUID attemptId, UUID participantId, String token, Deadline deadline, Counts c) {
        List<Credential> valid = identityProvider.credentials(participantId, "VALID", token, deadline);
        for (Credential credential : valid) {
            check(deadline);
            WriteOutcome outcome = identityProvider.changeCredential(
                    credential.credentialId(),
                    "SUSPENDED",
                    "Off-boarding attempt " + attemptId + ": suspended after the Offboarding mark",
                    token,
                    deadline);
            if (outcome != WriteOutcome.DONE) {
                log.warn(
                        "Attempt {}: suspension of credential {} failed ({})",
                        attemptId,
                        credential.credentialId(),
                        outcome);
            }
        }
        check(deadline);
        Set<String> toRevoke = new LinkedHashSet<>();
        valid.forEach(v -> toRevoke.add(v.credentialId()));
        identityProvider
                .credentials(participantId, "SUSPENDED", token, deadline)
                .forEach(s -> toRevoke.add(s.credentialId()));
        for (String credentialId : toRevoke) {
            check(deadline);
            revokeOne(attemptId, credentialId, token, deadline, c);
        }
    }

    private void revokeOne(UUID attemptId, String credentialId, String token, Deadline deadline, Counts c) {
        String status;
        try {
            status = identityProvider.credentialStatus(credentialId, token, deadline);
        } catch (NeighbourUnavailableException e) {
            c.failedRevocations++;
            log.warn(
                    "Attempt {}: credential {} could not be read before its revocation: {}",
                    attemptId,
                    credentialId,
                    e.getMessage());
            return;
        }
        if ("REVOKED".equals(status) || "EXPIRED".equals(status)) {
            log.info("Attempt {}: credential {} found {}; skipped and not counted", attemptId, credentialId, status);
            return;
        }
        WriteOutcome outcome = identityProvider.changeCredential(
                credentialId, "REVOKED", "Off-boarding attempt " + attemptId + ": revoked", token, deadline);
        if (outcome == WriteOutcome.DONE) {
            c.revoked++;
        } else {
            c.failedRevocations++;
            log.warn("Attempt {}: revocation of credential {} failed ({})", attemptId, credentialId, outcome);
        }
    }

    private boolean disableAccounts(UUID participantId, Operator operator, Deadline deadline, Counts c) {
        check(deadline);
        List<UUID> users;
        try {
            users = onboarding.tier1Users(participantId, deadline);
        } catch (NeighbourUnavailableException e) {
            log.warn("Recorded Tier 1 accounts of {} could not be read: {}", participantId, e.getMessage());
            return false;
        }
        for (UUID userId : users) {
            check(deadline);
            disableOne(userId, operator, deadline, c);
        }
        if (c.failedAccounts > 0) {
            log.warn(
                    "{} Tier 1 accounts of {} could not be disabled; OFFBOARDED skipped",
                    c.failedAccounts,
                    participantId);
            return false;
        }
        return true;
    }

    private void disableOne(UUID userId, Operator operator, Deadline deadline, Counts c) {
        Optional<ObjectNode> user;
        try {
            user = usersRoles.user(userId, operator.id(), deadline);
        } catch (NeighbourUnavailableException e) {
            c.failedAccounts++;
            log.warn("Tier 1 account {} could not be read: {}", userId, e.getMessage());
            return;
        }
        if (user.isEmpty() || !user.get().get("enabled").asBoolean()) {
            log.info("Tier 1 account {} unknown or already disabled; counts as done", userId);
            return;
        }
        if (usersRoles.disable(userId, user.get(), operator.id(), deadline)) {
            c.disabledUserIds.add(userId);
        } else {
            c.failedAccounts++;
            log.warn("Tier 1 account {} could not be disabled", userId);
        }
    }

    private void setOffboarded(UUID participantId, Deadline deadline, Counts c) {
        check(deadline);
        WriteOutcome outcome = identityProvider.setStatus(participantId, ParticipantStatus.OFFBOARDED, deadline);
        if (outcome != WriteOutcome.DONE) {
            ParticipantStatus readBack;
            try {
                readBack = identityProvider.status(participantId, deadline);
            } catch (NeighbourUnavailableException e) {
                log.warn("Setting {} to OFFBOARDED failed and the status could not be read back", participantId);
                return;
            }
            if (readBack != ParticipantStatus.OFFBOARDED) {
                log.warn("Setting {} to OFFBOARDED failed ({}); status read back {}", participantId, outcome, readBack);
                return;
            }
        }
        c.status = ParticipantStatus.OFFBOARDED;
        c.completed = true;
    }

    private static void check(Deadline deadline) {
        if (deadline.expired()) {
            throw new DeadlineReached();
        }
    }
}
