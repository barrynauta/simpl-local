package eu.europa.ec.simpl.onboarding.repo;

import eu.europa.ec.simpl.onboarding.domain.AccountDeletionEntity;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface AccountDeletionRepository extends JpaRepository<AccountDeletionEntity, String> {

    /** Least recently tried first, so a failing account never blocks the others. */
    @Query("select a.sub from AccountDeletionEntity a order by a.lastAttemptAt asc nulls first, a.requestedAt asc")
    List<String> nextSubs(Pageable page);
}
