package eu.europa.ec.simpl.onboarding.persistence;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RuleExecutionRepository extends JpaRepository<RuleExecutionEntity, UUID> {

    List<RuleExecutionEntity> findByRequestId(UUID requestId);
}
