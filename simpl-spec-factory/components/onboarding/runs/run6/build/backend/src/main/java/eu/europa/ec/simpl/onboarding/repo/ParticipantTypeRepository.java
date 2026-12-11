package eu.europa.ec.simpl.onboarding.repo;

import eu.europa.ec.simpl.onboarding.domain.ParticipantTypeEntity;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ParticipantTypeRepository extends JpaRepository<ParticipantTypeEntity, UUID> {
    Optional<ParticipantTypeEntity> findByValueIgnoreCase(String value);

    List<ParticipantTypeEntity> findAllByOrderByValueAsc();
}
