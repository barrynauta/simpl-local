package eu.simpl.onboarding.persistence;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RuleExecutionRepository extends JpaRepository<RuleExecutionEntity, UUID> {

    boolean existsBySourceRuleId(UUID sourceRuleId);
}
