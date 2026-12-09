package eu.simpl.onboarding.domain;

public interface MimeTypeRepository extends org.springframework.data.jpa.repository.JpaRepository<MimeType, java.util.UUID> {
    java.util.Optional<MimeType> findByValue(String value);
}
