package eu.simpl.onboarding.domain;

import jakarta.persistence.*;
import java.util.UUID;

/** Onboarding request status with its label (D28 settled: labels can be changed with setLabel). */
@Entity
@Table(name = "onboarding_status")
public class StatusLabel {
    @Id
    public UUID id;
    @Enumerated(EnumType.STRING)
    public RequestStatus value;
    public String label;
}
