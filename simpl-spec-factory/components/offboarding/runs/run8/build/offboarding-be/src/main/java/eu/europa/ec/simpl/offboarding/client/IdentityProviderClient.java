package eu.europa.ec.simpl.offboarding.client;

import eu.europa.ec.simpl.offboarding.domain.Deadline;
import eu.europa.ec.simpl.offboarding.domain.Participant;
import eu.europa.ec.simpl.offboarding.domain.ParticipantStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** The Identity Provider operations the Offboarding service uses (I3 to I6). */
public interface IdentityProviderClient {

    /** Outcome of a write: done, refused by the Identity Provider (4xx), or no usable answer. */
    enum WriteOutcome {
        DONE,
        REFUSED,
        FAILED
    }

    /**
     * A credential as listed.
     *
     * @param credentialId the credential id
     * @param status its status
     */
    record Credential(String credentialId, String status) {}

    /** getParticipant with the service token participant:read; empty for 404. */
    Optional<Participant> participant(UUID participantId, Deadline deadline);

    /** getParticipantStatus, the read-back after a status change. */
    ParticipantStatus status(UUID participantId, Deadline deadline);

    /** updateParticipantStatus with the service token participant:offboard. */
    WriteOutcome setStatus(UUID participantId, ParticipantStatus status, Deadline deadline);

    /** Every credential of the participant with the given status, page by page (pageSize 100, M3, D149). */
    List<Credential> credentials(UUID participantId, String status, String exchangedToken, Deadline deadline);

    /** Whether the participant has a credential with the given status (first page only, A40). */
    boolean anyCredential(UUID participantId, String status, String exchangedToken, Deadline deadline);

    /** Status of one credential, read just before its revocation (A25). */
    String credentialStatus(String credentialId, String exchangedToken, Deadline deadline);

    /** PATCH of a credential's status with the reason the published body requires (M3). */
    WriteOutcome changeCredential(
            String credentialId, String status, String reason, String exchangedToken, Deadline deadline);
}
