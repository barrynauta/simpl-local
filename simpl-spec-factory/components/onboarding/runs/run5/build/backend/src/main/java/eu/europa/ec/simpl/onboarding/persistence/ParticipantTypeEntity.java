package eu.europa.ec.simpl.onboarding.persistence;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/** A participant type (D33). */
@Entity
@Table(name = "participant_type")
public class ParticipantTypeEntity extends LabelledValueEntity {}
