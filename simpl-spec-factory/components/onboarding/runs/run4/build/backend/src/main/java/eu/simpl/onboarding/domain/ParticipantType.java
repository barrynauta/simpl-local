package eu.simpl.onboarding.domain;

import jakarta.persistence.*;
import java.util.UUID;

/** Participant type value set (D33): four seeded rows. */
@Entity
@Table(name = "participant_type")
public class ParticipantType {
    @Id
    public UUID id;
    public String value;
    public String label;
}
