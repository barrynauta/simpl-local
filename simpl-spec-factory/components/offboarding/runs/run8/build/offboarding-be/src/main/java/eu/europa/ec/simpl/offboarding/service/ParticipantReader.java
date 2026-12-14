package eu.europa.ec.simpl.offboarding.service;

import eu.europa.ec.simpl.offboarding.client.IdentityProviderClient;
import eu.europa.ec.simpl.offboarding.client.NeighbourUnavailableException;
import eu.europa.ec.simpl.offboarding.domain.ApiProblem;
import eu.europa.ec.simpl.offboarding.domain.Deadline;
import eu.europa.ec.simpl.offboarding.domain.Participant;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** Reads the participant first for every operation (D5 order, A29): unknown answers 404, a failure 503. */
@Component
public class ParticipantReader {

    private final IdentityProviderClient identityProvider;

    public ParticipantReader(IdentityProviderClient identityProvider) {
        this.identityProvider = identityProvider;
    }

    public Participant read(UUID participantId, Deadline deadline) {
        try {
            return identityProvider
                    .participant(participantId, deadline)
                    .orElseThrow(() -> ApiProblem.notFound("The participant does not exist."));
        } catch (NeighbourUnavailableException e) {
            throw ApiProblem.unavailable("The Identity Provider could not be reached.", e);
        }
    }
}
