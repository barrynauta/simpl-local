package eu.simpl.onboarding.domain;

public interface StatusLabelRepository extends org.springframework.data.jpa.repository.JpaRepository<StatusLabel, java.util.UUID> {
    java.util.Optional<StatusLabel> findByValue(RequestStatus value);
}
