package eu.europa.ec.simpl.domebridge.application.port;

import eu.europa.ec.simpl.domebridge.domain.Onboarding;
import java.util.Optional;

/** Store of the one onboarding of the data space. */
public interface OnboardingRepository {

    Optional<Onboarding> find();

    /** Reads the onboarding and keeps its state unchanged until the transaction ends. */
    Optional<Onboarding> findAndHold();

    /** Stores the first onboarding; false when one exists. */
    boolean insert(Onboarding onboarding);

    /** Stores the next version; false when the version before it is no longer the stored one. */
    boolean update(Onboarding onboarding);
}
