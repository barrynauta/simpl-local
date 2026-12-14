package eu.europa.ec.simpl.offboarding.client;

import eu.europa.ec.simpl.offboarding.client.NeighbourModels.CredentialRecord;
import eu.europa.ec.simpl.offboarding.client.NeighbourModels.ParticipantRecord;
import eu.europa.ec.simpl.offboarding.client.NeighbourModels.ParticipantStatusRecord;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** The Identity Provider Tier 1 operations the off-boarding uses (I3, I4, I5, I6). */
public interface IdentityProviderClient {

    Optional<ParticipantRecord> getParticipant(UUID participantId);

    Optional<ParticipantStatusRecord> getParticipantStatus(UUID participantId);

    void updateParticipantStatus(UUID participantId, String status);

    /** Lists the credentials of the participant with the given status, page by page (D149). */
    List<CredentialRecord> listCredentials(UUID participantId, String status, int page, int pageSize);

    /** Reads one credential's status (A25); empty when the credential is not known. */
    Optional<String> getCredentialStatus(String credentialId);

    /** Suspends or revokes a credential. Returns true when the PATCH succeeded. */
    boolean updateCredential(String credentialId, String status, String reason);
}
