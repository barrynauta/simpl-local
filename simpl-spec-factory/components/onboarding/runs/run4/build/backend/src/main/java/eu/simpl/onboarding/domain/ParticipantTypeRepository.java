package eu.simpl.onboarding.domain;

public interface ParticipantTypeRepository extends org.springframework.data.jpa.repository.JpaRepository<ParticipantType, java.util.UUID> {
    java.util.Optional<ParticipantType> findByValue(String value);
}
