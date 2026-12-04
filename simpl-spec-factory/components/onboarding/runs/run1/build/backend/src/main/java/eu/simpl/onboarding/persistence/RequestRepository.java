package eu.simpl.onboarding.persistence;

import eu.simpl.onboarding.domain.OnboardingStatus;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RequestRepository extends JpaRepository<RequestEntity, UUID>, JpaSpecificationExecutor<RequestEntity> {

    long countByOwnerSub(String ownerSub);

    boolean existsByOwnerSubAndOrganizationKey(String ownerSub, String organizationKey);

    boolean existsByTemplateId(UUID templateId);

    List<RequestEntity> findByOwnerSubAndStatusIn(String ownerSub, Collection<OnboardingStatus> statuses);

    /** IN_PROGRESS requests whose timeframe has passed since their last status change (decision D12). */
    @Query(
            value = "select id from onboarding_request where status = 'IN_PROGRESS' and last_status_update_at"
                    + " + (expiration_timeframe::bigint * (case expiration_unit when 'HOUR' then 1"
                    + " when 'DAY' then 24 else 8760 end) * :hourMillis) * interval '1 millisecond' <= :now"
                    + " order by last_status_update_at limit 200",
            nativeQuery = true)
    List<UUID> findExpiredIds(@Param("now") Instant now, @Param("hourMillis") long hourMillis);

    @Query("select r.id from RequestEntity r where r.status = :status and r.lastStatusUpdateAt < :before"
            + " order by r.lastStatusUpdateAt")
    List<UUID> findIdsByStatusChangedBefore(
            @Param("status") OnboardingStatus status, @Param("before") Instant before, Pageable pageable);

    @Query("select count(r) from RequestEntity r where r.ownerSub = :sub and r.id <> :id")
    long countOtherRequests(@Param("sub") String sub, @Param("id") UUID id);
}
