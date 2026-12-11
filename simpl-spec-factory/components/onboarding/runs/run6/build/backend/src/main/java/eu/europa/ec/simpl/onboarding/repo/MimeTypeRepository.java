package eu.europa.ec.simpl.onboarding.repo;

import eu.europa.ec.simpl.onboarding.domain.MimeTypeEntity;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MimeTypeRepository extends JpaRepository<MimeTypeEntity, UUID> {
    boolean existsByValue(String value);

    boolean existsByValueAndIdNot(String value, UUID id);
}
