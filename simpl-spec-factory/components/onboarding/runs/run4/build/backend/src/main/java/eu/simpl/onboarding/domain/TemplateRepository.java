package eu.simpl.onboarding.domain;

public interface TemplateRepository extends org.springframework.data.jpa.repository.JpaRepository<Template, java.util.UUID> {
    java.util.Optional<Template> findByParticipantTypeId(java.util.UUID participantTypeId);
}
