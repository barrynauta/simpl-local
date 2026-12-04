package eu.simpl.onboarding.request;

import eu.simpl.onboarding.persistence.AccountDeletionEntity;
import eu.simpl.onboarding.persistence.AccountDeletionRepository;
import eu.simpl.onboarding.security.CurrentUser;
import java.time.Clock;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** DELETE /tier1/v2/user: marks the caller's account; the account deletion job does the rest (decision D13). */
@Service
public class AccountService {

    private final AccountDeletionRepository deletions;
    private final Clock clock;

    public AccountService(AccountDeletionRepository deletions, Clock clock) {
        this.deletions = deletions;
        this.clock = clock;
    }

    @Transactional
    public void markForDeletion(CurrentUser user) {
        if (!deletions.existsById(user.sub())) {
            deletions.save(new AccountDeletionEntity(user.sub(), user.username(), clock.instant()));
        }
    }
}
