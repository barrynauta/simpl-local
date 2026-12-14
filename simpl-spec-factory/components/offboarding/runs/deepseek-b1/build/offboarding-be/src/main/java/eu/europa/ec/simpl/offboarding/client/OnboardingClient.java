package eu.europa.ec.simpl.offboarding.client;

import eu.europa.ec.simpl.offboarding.client.NeighbourModels.Tier1UsersResponse;
import java.util.UUID;

/** The Onboarding read of the recorded Tier 1 user ids (I14). */
public interface OnboardingClient {

    Tier1UsersResponse getParticipantTier1Users(UUID participantId);
}
