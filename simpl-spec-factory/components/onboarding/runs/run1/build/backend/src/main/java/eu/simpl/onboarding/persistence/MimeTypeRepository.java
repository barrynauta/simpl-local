package eu.simpl.onboarding.persistence;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MimeTypeRepository extends JpaRepository<MimeTypeEntity, UUID> {

    @Query("select count(d) > 0 from DocumentTemplateEntity d where d.mimeType.id = :id")
    boolean usedByDocumentTemplate(@Param("id") UUID id);

    @Query("select count(d) > 0 from DocumentEntity d where d.mimeTypeId = :id")
    boolean usedByDocument(@Param("id") UUID id);
}
