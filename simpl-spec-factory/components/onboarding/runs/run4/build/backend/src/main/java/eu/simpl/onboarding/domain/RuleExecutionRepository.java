package eu.simpl.onboarding.domain;

public interface RuleExecutionRepository extends org.springframework.data.jpa.repository.JpaRepository<RuleExecution, java.util.UUID> {
    java.util.List<RuleExecution> findByRequestIdOrderByPosition(java.util.UUID requestId);
    java.util.List<RuleExecution> findByRequestIdIn(java.util.Collection<java.util.UUID> requestIds);
    boolean existsByRuleId(java.util.UUID ruleId);
}
