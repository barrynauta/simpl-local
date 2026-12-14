package eu.europa.ec.simpl.onboarding.persistence;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/** An onboarding request status with its label (D28). */
@Entity
@Table(name = "onboarding_status")
public class OnboardingStatusEntity extends LabelledValueEntity {}
