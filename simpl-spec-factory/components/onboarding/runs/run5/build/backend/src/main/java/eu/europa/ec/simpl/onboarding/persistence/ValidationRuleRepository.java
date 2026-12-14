package eu.europa.ec.simpl.onboarding.persistence;

import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ValidationRuleRepository extends JpaRepository<ValidationRuleEntity, UUID> {

    List<ValidationRuleEntity> findByTemplateIdAndParentIsNull(UUID templateId, Sort sort);

    List<ValidationRuleEntity> findByTemplateId(UUID templateId);

    @Query("select count(r) > 0 from ValidationRuleEntity r where r.documentTemplate.id = :documentTemplateId")
    boolean isDocumentTemplateUsed(UUID documentTemplateId);
}
