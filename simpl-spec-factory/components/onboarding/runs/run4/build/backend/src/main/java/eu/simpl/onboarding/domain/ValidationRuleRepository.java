package eu.simpl.onboarding.domain;

public interface ValidationRuleRepository extends org.springframework.data.jpa.repository.JpaRepository<ValidationRuleEntity, java.util.UUID> {
    java.util.List<ValidationRuleEntity> findByTemplateIdOrderByPosition(java.util.UUID templateId);
    void deleteByTemplateId(java.util.UUID templateId);
}
