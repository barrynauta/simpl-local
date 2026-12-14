package eu.europa.ec.simpl.onboarding.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import java.util.UUID;

/** Reference data with a stable id, an enum value and a label (participant type, onboarding status). */
@MappedSuperclass
public abstract class LabelledValueEntity {

    @jakarta.persistence.Id
    private UUID id;

    @Column(nullable = false, unique = true)
    private String value;

    @Column(nullable = false)
    private String label;

    @Column(nullable = false)
    private int position;

    public UUID getId() {
        return id;
    }

    public String getValue() {
        return value;
    }

    public String getLabel() {
        return label;
    }

    public int getPosition() {
        return position;
    }

    public void setLabel(String label) {
        this.label = label;
    }
}
