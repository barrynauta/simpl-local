package eu.europa.ec.simpl.onboarding.repo;

import eu.europa.ec.simpl.onboarding.domain.RequestEntity;
import eu.europa.ec.simpl.onboarding.domain.RequestStatus;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

public interface RequestRepository extends JpaRepository<RequestEntity, UUID>, JpaSpecificationExecutor<RequestEntity> {

    boolean existsByTemplateId(UUID templateId);

    @Query(
            "select count(r) > 0 from RequestEntity r where r.applicantSub = :sub and lower(r.organization) = lower(:org)")
    boolean existsForApplicantAndOrganization(String sub, String org);

    long countByApplicantSub(String sub);

    List<RequestEntity> findByApplicantSubOrderByCreatedAtDesc(String sub);

    /** Ids of requests in a status, oldest status change first, so a failing item never blocks the others. */
    @Query("select r.id from RequestEntity r where r.status = :status order by r.lastStatusUpdateAt asc, r.id asc")
    List<UUID> idsInStatus(RequestStatus status, Pageable page);

    /** Retention candidates, the ones tried longest ago first (never tried first). */
    @Query("select r.id from RequestEntity r where r.status = :status and r.lastStatusUpdateAt < :before"
            + " order by r.retentionAttemptAt asc nulls first, r.lastStatusUpdateAt asc, r.id asc")
    List<UUID> retentionCandidates(RequestStatus status, Instant before, Pageable page);

    @Query("select r.id from RequestEntity r where r.applicantSub = :sub and r.status in :statuses")
    List<UUID> idsOfApplicantInStatuses(String sub, Collection<RequestStatus> statuses);
}
