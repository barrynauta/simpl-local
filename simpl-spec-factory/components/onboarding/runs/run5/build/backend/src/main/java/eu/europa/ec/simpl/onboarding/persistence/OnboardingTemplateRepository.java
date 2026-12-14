package eu.europa.ec.simpl.onboarding.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OnboardingTemplateRepository extends JpaRepository<OnboardingTemplateEntity, UUID> {

    Optional<OnboardingTemplateEntity> findByParticipantType(String participantType);

    List<OnboardingTemplateEntity> findAllByOrderByCreationTimestampAsc();
}
