package eu.europa.ec.simpl.onboarding.repo;

import eu.europa.ec.simpl.onboarding.domain.RequestStatus;
import eu.europa.ec.simpl.onboarding.domain.StatusEntity;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StatusRepository extends JpaRepository<StatusEntity, UUID> {
    Optional<StatusEntity> findByValue(RequestStatus value);
}
