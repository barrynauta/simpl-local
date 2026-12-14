package eu.europa.ec.simpl.offboarding.client;

import eu.europa.ec.simpl.offboarding.domain.Deadline;
import java.util.List;
import java.util.UUID;

/** The Tier 1 user ids Onboarding recorded for a participant (I14, D105). */
public interface OnboardingClient {

    /** The recorded ids; throws NeighbourUnavailableException for any answer but 200 with a valid body. */
    List<UUID> tier1Users(UUID participantId, Deadline deadline);
}
