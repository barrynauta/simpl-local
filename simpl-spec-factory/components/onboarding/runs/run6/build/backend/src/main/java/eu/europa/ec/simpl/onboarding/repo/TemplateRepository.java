package eu.europa.ec.simpl.onboarding.repo;

import eu.europa.ec.simpl.onboarding.domain.TemplateEntity;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface TemplateRepository extends JpaRepository<TemplateEntity, UUID> {
    Optional<TemplateEntity> findByParticipantTypeId(UUID participantTypeId);

    boolean existsByParticipantTypeIdAndIdNot(UUID participantTypeId, UUID id);

    List<TemplateEntity> findAllByOrderByCreatedAtAsc();

    @Query(value = "select count(*) > 0 from document_template where mime_type_id = :mimeTypeId", nativeQuery = true)
    boolean mimeTypeUsed(UUID mimeTypeId);
}
