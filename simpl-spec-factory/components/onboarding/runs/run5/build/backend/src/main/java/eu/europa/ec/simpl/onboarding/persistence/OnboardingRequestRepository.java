package eu.europa.ec.simpl.onboarding.persistence;

import eu.europa.ec.simpl.onboarding.domain.RequestStatus;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

public interface OnboardingRequestRepository
        extends JpaRepository<OnboardingRequestEntity, UUID>, JpaSpecificationExecutor<OnboardingRequestEntity> {

    List<OnboardingRequestEntity> findByApplicantId(String applicantId);

    boolean existsByTemplateId(UUID templateId);

    List<OnboardingRequestEntity> findByStatus(RequestStatus status);

    List<OnboardingRequestEntity> findByStatusAndLastStatusUpdateTimestampBefore(RequestStatus status, Instant before);

    List<OnboardingRequestEntity> findByApplicantIdAndStatusIn(String applicantId, Collection<RequestStatus> statuses);

    @Query("select count(s) > 0 from RuleSnapshotEntity s where s.sourceRuleId = :ruleId")
    boolean isRuleUsed(UUID ruleId);
}
