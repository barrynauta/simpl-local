package eu.europa.ec.simpl.onboarding.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ParticipantTypeRepository extends JpaRepository<ParticipantTypeEntity, UUID> {

    List<ParticipantTypeEntity> findAllByOrderByPositionAsc();

    Optional<ParticipantTypeEntity> findByValue(String value);
}
