package eu.europa.ec.simpl.onboarding.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OnboardingStatusRepository extends JpaRepository<OnboardingStatusEntity, UUID> {

    List<OnboardingStatusEntity> findAllByOrderByPositionAsc();

    Optional<OnboardingStatusEntity> findByValue(String value);
}
