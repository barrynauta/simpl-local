package eu.europa.ec.simpl.onboarding.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

/** One of the four participant types (D33), seeded by the migration. */
@Entity
@Table(name = "participant_type")
public class ParticipantTypeEntity {
    @Id
    public UUID id;

    @Column(nullable = false)
    public String value;

    @Column(nullable = false)
    public String label;
}
