package eu.simpl.onboarding.domain;

public interface OnboardingRequestRepository extends org.springframework.data.jpa.repository.JpaRepository<OnboardingRequest, java.util.UUID> {
    java.util.List<OnboardingRequest> findByApplicantId(String applicantId);
    boolean existsByTemplateId(java.util.UUID templateId);
    java.util.List<OnboardingRequest> findByStatus(RequestStatus status);
    @org.springframework.data.jpa.repository.Query("select r from OnboardingRequest r where r.status = :status and r.lastStatusUpdateAt < :before")
    java.util.List<OnboardingRequest> findByStatusAndLastStatusUpdateAtBefore(@org.springframework.data.repository.query.Param("status") RequestStatus status, @org.springframework.data.repository.query.Param("before") java.time.Instant before);
}
