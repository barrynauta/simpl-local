package eu.simpl.onboarding.persistence;

import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface AccountDeletionRepository extends JpaRepository<AccountDeletionEntity, String> {

    @Query("select a from AccountDeletionEntity a order by a.requestedAt")
    List<AccountDeletionEntity> findOldest(Pageable pageable);
}
