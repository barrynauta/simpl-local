package eu.europa.ec.simpl.onboarding.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

/** A request status with its label; the label can be changed with setLabel (D28). */
@Entity
@Table(name = "onboarding_status")
public class StatusEntity {
    @Id
    public UUID id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    public RequestStatus value;

    @Column(nullable = false)
    public String label;
}
