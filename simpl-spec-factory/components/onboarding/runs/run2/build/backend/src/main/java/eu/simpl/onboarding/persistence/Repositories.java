package eu.simpl.onboarding.persistence;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Spring Data repositories of the component. */
public final class Repositories {

    private Repositories() {
    }

    public interface MimeTypes extends JpaRepository<MimeTypeEntity, UUID> {
        @Query("select m from MimeTypeEntity m where lower(m.value) = lower(:value)")
        Optional<MimeTypeEntity> findByValueIgnoreCase(@Param("value") String value);

        Page<MimeTypeEntity> findAll(Pageable pageable);
    }

    public interface Templates extends JpaRepository<TemplateEntity, UUID> {
        Optional<TemplateEntity> findByParticipantType(String participantType);

        List<TemplateEntity> findAllByOrderByParticipantTypeAsc();
    }

    public interface DocumentTemplates extends JpaRepository<DocumentTemplateEntity, UUID> {
        List<DocumentTemplateEntity> findByTemplateIdOrderByPositionAsc(UUID templateId);

        boolean existsByMimeTypeId(UUID mimeTypeId);
    }

    public interface Rules extends JpaRepository<RuleEntity, UUID> {
        List<RuleEntity> findByTemplateIdAndParentIdIsNull(UUID templateId);

        List<RuleEntity> findByParentIdOrderByPositionAsc(UUID parentId);

        List<RuleEntity> findByTemplateId(UUID templateId);

        boolean existsByDocumentTemplateId(UUID documentTemplateId);
    }

    public interface Requests extends JpaRepository<RequestEntity, UUID>, JpaSpecificationExecutor<RequestEntity> {
        long countByOwnerSub(String ownerSub);

        boolean existsByOwnerSubAndOrganizationKey(String ownerSub, String organizationKey);

        boolean existsByTemplateId(UUID templateId);

        List<RequestEntity> findByOwnerSubAndStatusIn(String ownerSub, Collection<String> statuses);

        @Query("select r.id from RequestEntity r where r.status = 'EVALUATING' and r.evaluationStartedAt < :before")
        List<UUID> findStuck(@Param("before") Instant before);

        @Query("select r.id from RequestEntity r where r.status = 'REJECTED' and r.lastStatusUpdateAt < :before")
        List<UUID> findRetentionCandidates(@Param("before") Instant before);

        @Query(value = "select id from onboarding_request where status = 'IN_PROGRESS' and last_status_update_at"
                + " + (expiration_timeframe * (case expiration_unit when 'HOUR' then 1 when 'DAY' then 24"
                + " else 8760 end) * :hourMillis) * interval '1 millisecond' < now()", nativeQuery = true)
        List<UUID> findExpired(@Param("hourMillis") long hourMillis);

        @Modifying
        @Query(value = "delete from onboarding_request where id = :id", nativeQuery = true)
        int deleteNow(@Param("id") UUID id);

        List<RequestEntity> findByOwnerSub(String ownerSub);

        /** Additive writes touch updateTimestamp without the optimistic lock (D61). */
        @Modifying(flushAutomatically = true, clearAutomatically = true)
        @Query("update RequestEntity r set r.updatedAt = :now where r.id = :id")
        int touch(@Param("id") UUID id, @Param("now") Instant now);
    }

    public interface Documents extends JpaRepository<DocumentEntity, UUID> {
        List<DocumentEntity> findByRequestIdOrderByPositionAsc(UUID requestId);

        List<DocumentEntity> findByRequestIdInOrderByPositionAsc(Collection<UUID> requestIds);

        Optional<DocumentEntity> findByIdAndRequestId(UUID id, UUID requestId);

        boolean existsByMimeTypeId(UUID mimeTypeId);

        @Query("select coalesce(max(d.position), -1) from DocumentEntity d where d.requestId = :requestId")
        int maxPosition(@Param("requestId") UUID requestId);
    }

    public interface DocumentContents extends JpaRepository<DocumentContentEntity, UUID> {
    }

    public interface Comments extends JpaRepository<CommentEntity, UUID> {
        List<CommentEntity> findByRequestIdOrderByCreatedAtDesc(UUID requestId);

        List<CommentEntity> findByRequestIdInOrderByCreatedAtDesc(Collection<UUID> requestIds);
    }

    public interface Executions extends JpaRepository<RuleExecutionEntity, UUID> {
        List<RuleExecutionEntity> findByRequestIdOrderByPositionAsc(UUID requestId);

        List<RuleExecutionEntity> findByRequestIdInOrderByPositionAsc(Collection<UUID> requestIds);

        boolean existsBySourceRuleId(UUID sourceRuleId);

        boolean existsBySourceRuleIdIn(Collection<UUID> sourceRuleIds);

        /** Content of a document changed or was deleted: its executions wait for the next submit (D10). */
        @Modifying(flushAutomatically = true)
        @Query("update RuleExecutionEntity e set e.status = 'NOT_EXECUTED', e.remarks = null, e.executionStart = null,"
                + " e.executionEnd = null, e.runToken = null where e.requestId = :requestId"
                + " and e.documentIds like concat('%', :documentId, '%')")
        int resetForDocument(@Param("requestId") UUID requestId, @Param("documentId") String documentId);
    }

    public interface Outbox extends JpaRepository<OutboxEntity, UUID> {
        @Query("select o from OutboxEntity o where o.status = 'PENDING' and o.nextAttemptAt <= :now order by o.createdAt")
        List<OutboxEntity> findDue(@Param("now") Instant now, Pageable pageable);
    }

    public interface AccountDeletions extends JpaRepository<AccountDeletionEntity, String> {
    }
}
