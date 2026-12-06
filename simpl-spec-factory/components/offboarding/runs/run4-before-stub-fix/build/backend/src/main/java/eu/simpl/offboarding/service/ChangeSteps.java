package eu.simpl.offboarding.service;

import eu.simpl.offboarding.clients.AccountClients;
import eu.simpl.offboarding.clients.Deadline;
import eu.simpl.offboarding.clients.IdpClient;
import eu.simpl.offboarding.clients.IdpClient.CredentialRef;
import eu.simpl.offboarding.clients.TokenService;
import eu.simpl.offboarding.domain.Types.CredentialStatus;
import eu.simpl.offboarding.domain.Types.ParticipantStatus;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.stereotype.Component;

/**
 * The change steps after the Offboarding mark (AD-23, decision 8, AD-21, D130, D136): suspend every VALID
 * credential, then revoke every VALID or SUSPENDED one (each read just before, A25), then disable the recorded
 * Tier 1 accounts, then set OFFBOARDED. Every item is tried; a failure skips the later steps. The progress is
 * shared with the caller, which may abandon the steps at the call deadline.
 */
@Component
public class ChangeSteps {

    private final IdpClient idp;
    private final AccountClients accounts;
    private final TokenService tokens;

    public ChangeSteps(IdpClient idp, AccountClients accounts, TokenService tokens) {
        this.idp = idp;
        this.accounts = accounts;
        this.tokens = tokens;
    }

    /** Counts and state of the change steps, readable from another thread. */
    public static final class Progress {
        final AtomicInteger revoked = new AtomicInteger();
        final AtomicInteger failedRevocations = new AtomicInteger();
        final AtomicInteger failedAccounts = new AtomicInteger();
        final List<String> disabledUserIds = Collections.synchronizedList(new ArrayList<>());
        final AtomicBoolean offboarded = new AtomicBoolean();
        final AtomicBoolean abandoned = new AtomicBoolean();

        public int revoked() {
            return revoked.get();
        }

        public int failedRevocations() {
            return failedRevocations.get();
        }

        public int failedAccounts() {
            return failedAccounts.get();
        }

        public List<String> disabledUserIds() {
            synchronized (disabledUserIds) {
                return List.copyOf(disabledUserIds);
            }
        }

        public boolean offboarded() {
            return offboarded.get();
        }

        public void abandon() {
            abandoned.set(true);
        }

        boolean stopped() {
            return abandoned.get() || Thread.currentThread().isInterrupted();
        }
    }

    public void execute(Plan plan, Deadline deadline, Progress progress) {
        Optional<String> token = tokens.exchange(plan.operator().token(), deadline);
        if (token.isEmpty() || progress.stopped()) {
            return;
        }
        suspendValid(plan, token.get(), deadline, progress);
        if (!revokeAll(plan, token.get(), deadline, progress) || progress.stopped()) {
            return;
        }
        if (!disableAccounts(plan, deadline, progress) || progress.stopped()) {
            return;
        }
        progress.offboarded.set(setOffboarded(plan, deadline, progress));
    }

    void suspendValid(Plan plan, String token, Deadline deadline, Progress progress) {
        Optional<List<CredentialRef>> valid = idp.listCredentials(plan.participantId(), CredentialStatus.VALID, token, deadline);
        String reason = "Off-boarding attempt " + plan.id() + ": suspended after the Offboarding mark";
        for (CredentialRef credential : valid.orElse(List.of())) {
            if (progress.stopped()) {
                return;
            }
            idp.patchCredential(credential.credentialId(), CredentialStatus.SUSPENDED, reason, token, deadline);
        }
    }

    /** True when every credential was revoked or found REVOKED. */
    boolean revokeAll(Plan plan, String token, Deadline deadline, Progress progress) {
        List<CredentialRef> toRevoke = new ArrayList<>();
        for (CredentialStatus status : List.of(CredentialStatus.VALID, CredentialStatus.SUSPENDED)) {
            Optional<List<CredentialRef>> list = idp.listCredentials(plan.participantId(), status, token, deadline);
            if (list.isEmpty()) {
                progress.failedRevocations.incrementAndGet();
                return false;
            }
            list.get().stream().filter(c -> toRevoke.stream().noneMatch(r -> r.credentialId().equals(c.credentialId()))).forEach(toRevoke::add);
        }
        String reason = "Off-boarding attempt " + plan.id() + ": revoked";
        for (CredentialRef credential : toRevoke) {
            if (progress.stopped()) {
                return false;
            }
            Optional<CredentialStatus> now = idp.getCredentialStatus(credential.credentialId(), token, deadline);
            if (now.isEmpty()) {
                progress.failedRevocations.incrementAndGet();
            } else if (now.get() != CredentialStatus.REVOKED) {
                if (idp.patchCredential(credential.credentialId(), CredentialStatus.REVOKED, reason, token, deadline)) {
                    progress.revoked.incrementAndGet();
                } else {
                    progress.failedRevocations.incrementAndGet();
                }
            }
        }
        return progress.failedRevocations.get() == 0;
    }

    /** True when every recorded account is disabled or already done. */
    boolean disableAccounts(Plan plan, Deadline deadline, Progress progress) {
        Optional<List<String>> ids = accounts.recordedUserIds(plan.participantId(), deadline);
        if (ids.isEmpty()) {
            return false;
        }
        for (String userId : ids.get()) {
            if (progress.stopped()) {
                return false;
            }
            switch (accounts.disable(userId, plan.operator().userId(), deadline)) {
                case DISABLED -> progress.disabledUserIds.add(userId);
                case FAILED -> progress.failedAccounts.incrementAndGet();
                default -> { }
            }
        }
        return progress.failedAccounts.get() == 0;
    }

    boolean setOffboarded(Plan plan, Deadline deadline, Progress progress) {
        if (progress.stopped()) {
            return false;
        }
        if (idp.setStatus(plan.participantId(), ParticipantStatus.OFFBOARDED, deadline)) {
            return true;
        }
        return idp.getStatus(plan.participantId(), deadline).orElse(null) == ParticipantStatus.OFFBOARDED;
    }
}
