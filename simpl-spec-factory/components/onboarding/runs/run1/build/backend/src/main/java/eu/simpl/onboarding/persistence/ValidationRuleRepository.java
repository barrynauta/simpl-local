package eu.simpl.onboarding.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ValidationRuleRepository extends JpaRepository<ValidationRuleEntity, UUID> {

    List<ValidationRuleEntity> findByTemplateId(UUID templateId, Sort sort);

    List<ValidationRuleEntity> findByTemplateId(UUID templateId);

    Optional<ValidationRuleEntity> findByIdAndTemplateId(UUID id, UUID templateId);

    long countByTemplateId(UUID templateId);
}
