package eu.europa.ec.simpl.onboarding.persistence;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface MimeTypeRepository extends JpaRepository<MimeTypeEntity, UUID> {

    Optional<MimeTypeEntity> findByValue(String value);

    @Query("select count(d) > 0 from DocumentTemplateEntity d where d.mimeType.id = :id")
    boolean isUsedByDocumentTemplate(UUID id);

    @Query("select count(d) > 0 from RequestDocumentEntity d where d.mimeTypeId = :id")
    boolean isUsedByRequestDocument(UUID id);
}
