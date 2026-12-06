package eu.simpl.offboarding.service;

import eu.simpl.offboarding.client.Neighbours;
import eu.simpl.offboarding.domain.Types.Credential;
import eu.simpl.offboarding.domain.Types.CredentialStatus;
import eu.simpl.offboarding.domain.Types.ParticipantStatus;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;
import java.util.regex.Pattern;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

/**
 * The change steps after the Offboarding mark (AD-03, AD-05, AD-21, AD-23, decision 8): suspend every VALID
 * credential, revoke every VALID or SUSPENDED one (each one tried), disable the recorded Tier 1 accounts (each one
 * tried), then set OFFBOARDED. Counters are kept as the steps run, so an abandoned run still reports exact counts.
 */
public class ChangeSteps {

    private static final Pattern UUID_TEXT =
            Pattern.compile("^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$");

    /** How the change steps ended. */
    public enum Ending { OFFBOARDED, REVOCATION_FAILED, ACCOUNT_FAILED, STEP_FAILED }

    private final Neighbours neighbours;
    private final UUID participantId;
    private final UUID attemptId;
    private final String operatorId;
    private final Supplier<String> exchangedToken;

    final AtomicInteger revoked = new AtomicInteger();
    final AtomicInteger failedRevocations = new AtomicInteger();
    final AtomicInteger failedAccounts = new AtomicInteger();
    final List<UUID> disabledUserIds = Collections.synchronizedList(new ArrayList<>());

    public ChangeSteps(Neighbours neighbours, UUID participantId, UUID attemptId, String operatorId,
                       Supplier<String> exchangedToken) {
        this.neighbours = neighbours;
        this.participantId = participantId;
        this.attemptId = attemptId;
        this.operatorId = operatorId;
        this.exchangedToken = exchangedToken;
    }

    /** Runs every step; any exception ends the run as STEP_FAILED in the caller. */
    public Ending run() {
        String token = exchangedToken.get();
        List<Credential> valid = neighbours.listCredentials(participantId, CredentialStatus.VALID, token);
        List<Credential> suspended = neighbours.listCredentials(participantId, CredentialStatus.SUSPENDED, token);
        checkNotCancelled();
        for (Credential c : valid) {
            neighbours.patchCredential(c.credentialId(), CredentialStatus.SUSPENDED,
                    "Off-boarding attempt " + attemptId + ": suspended after the Offboarding mark", token);
            checkNotCancelled();
        }
        revokeAll(valid, suspended, token);
        if (failedRevocations.get() > 0) {
            return Ending.REVOCATION_FAILED;
        }
        disableAccounts();
        if (failedAccounts.get() > 0) {
            return Ending.ACCOUNT_FAILED;
        }
        checkNotCancelled();
        return setOffboarded() ? Ending.OFFBOARDED : Ending.STEP_FAILED;
    }

    private void revokeAll(List<Credential> valid, List<Credential> suspended, String token) {
        Map<String, Credential> all = new LinkedHashMap<>();
        valid.forEach(c -> all.putIfAbsent(c.credentialId(), c));
        suspended.forEach(c -> all.putIfAbsent(c.credentialId(), c));
        for (Credential c : all.values()) {
            checkNotCancelled();
            boolean alreadyRevoked = neighbours.credentialStatus(c.credentialId(), token)
                    .map(s -> s == CredentialStatus.REVOKED).orElse(false);
            if (alreadyRevoked) {
                continue;
            }
            if (neighbours.patchCredential(c.credentialId(), CredentialStatus.REVOKED,
                    "Off-boarding attempt " + attemptId + ": revoked", token)) {
                revoked.incrementAndGet();
            } else {
                failedRevocations.incrementAndGet();
            }
        }
    }

    private void disableAccounts() {
        List<String> userIds;
        try {
            userIds = neighbours.tier1Users(participantId);
        } catch (RuntimeException e) {
            failedAccounts.set(Math.max(1, failedAccounts.get()));
            readFailed = true;
            return;
        }
        for (String userId : userIds) {
            checkNotCancelled();
            if (!UUID_TEXT.matcher(userId).matches()) {
                failedAccounts.incrementAndGet();
                continue;
            }
            disableOne(userId);
        }
    }

    private boolean readFailed;

    /** Whether the read of the recorded ids failed (then failedAccounts is reported as 0). */
    public boolean accountReadFailed() {
        return readFailed;
    }

    private void disableOne(String userId) {
        Neighbours.UserRead read = neighbours.getUser(userId, operatorId);
        if (read instanceof Neighbours.UserGone) {
            return;
        }
        if (!(read instanceof Neighbours.UserFound(ObjectNode user))) {
            failedAccounts.incrementAndGet();
            return;
        }
        JsonNode enabled = user.get("enabled");
        if (enabled != null && enabled.isBoolean() && !enabled.asBoolean()) {
            return;
        }
        ObjectNode body = user.deepCopy();
        body.remove("password");
        body.put("enabled", false);
        if (neighbours.putUser(userId, body, operatorId)) {
            disabledUserIds.add(UUID.fromString(userId));
        } else {
            failedAccounts.incrementAndGet();
        }
    }

    private boolean setOffboarded() {
        boolean ok;
        try {
            ok = neighbours.setStatus(participantId, ParticipantStatus.OFFBOARDED);
        } catch (RuntimeException e) {
            ok = false;
        }
        if (ok) {
            return true;
        }
        Neighbours.ParticipantRead back = neighbours.readParticipant(participantId);
        return back instanceof Neighbours.Found(var p) && p.status() == ParticipantStatus.OFFBOARDED;
    }

    private static void checkNotCancelled() {
        if (Thread.currentThread().isInterrupted()) {
            throw new IllegalStateException("deadline reached");
        }
    }
}
