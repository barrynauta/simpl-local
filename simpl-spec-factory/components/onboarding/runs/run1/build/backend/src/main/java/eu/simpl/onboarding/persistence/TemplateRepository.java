package eu.simpl.onboarding.persistence;

import eu.simpl.onboarding.domain.ParticipantType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TemplateRepository extends JpaRepository<TemplateEntity, UUID> {

    Optional<TemplateEntity> findByParticipantType(ParticipantType participantType);
}
