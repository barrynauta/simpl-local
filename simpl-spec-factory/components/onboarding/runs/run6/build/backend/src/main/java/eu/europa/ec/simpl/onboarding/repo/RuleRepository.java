package eu.europa.ec.simpl.onboarding.repo;

import eu.europa.ec.simpl.onboarding.domain.RuleEntity;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface RuleRepository extends JpaRepository<RuleEntity, UUID> {

    @Query(
            value = "select * from validation_rule where template_id = :templateId and parent_id is null"
                    + " order by position, created_at",
            nativeQuery = true)
    List<RuleEntity> findTopLevel(UUID templateId);

    @Query(
            value = "select count(*) > 0 from validation_rule where id = :id and parent_id is null"
                    + " and template_id = :templateId",
            nativeQuery = true)
    boolean isTopLevelOf(UUID id, UUID templateId);

    @Query(
            value = "select count(*) > 0 from validation_rule where document_template_id in (:documentTemplateIds)",
            nativeQuery = true)
    boolean anyUsesDocumentTemplates(Collection<UUID> documentTemplateIds);

    @Query(value = "select count(*) > 0 from request_rule where source_rule_id = :ruleId", nativeQuery = true)
    boolean usedByRequests(UUID ruleId);

    @Modifying
    @Query(value = "delete from validation_rule where template_id = :templateId", nativeQuery = true)
    int deleteAllOfTemplate(UUID templateId);
}
