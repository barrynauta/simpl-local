package eu.europa.ec.simpl.offboarding.service;

import eu.europa.ec.simpl.offboarding.domain.Enums.ParticipantStatus;
import eu.europa.ec.simpl.offboarding.domain.OffboardingException;
import eu.europa.ec.simpl.offboarding.domain.ParticipantInfo;
import eu.europa.ec.simpl.offboarding.domain.ProblemType;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Reads participant P at the Identity Provider: 404 resourceNotFound, any failure 503 (OFFB-3/AC6, OFFB-9/AC13). */
@Component
@RequiredArgsConstructor
public class ParticipantReader {
    private final Ports.IdentityProvider identityProvider;
    private final Retrier retrier;

    public ParticipantInfo read(UUID participantId, Deadline deadline) {
        try {
            return retrier.call(() -> identityProvider.getParticipant(participantId, deadline), deadline)
                    .orElseThrow(() ->
                            new OffboardingException(ProblemType.RESOURCE_NOT_FOUND, "The participant does not exist"));
        } catch (NeighbourException e) {
            throw new OffboardingException(
                    ProblemType.DEPENDENCY_UNAVAILABLE, "The Identity Provider is unavailable", e);
        }
    }

    /** Refuses an OFFBOARDED participant or the governance authority (D148, AD-17). */
    public static void requireNotOffboardedNorAuthority(ParticipantInfo participant) {
        if (participant.status() == ParticipantStatus.OFFBOARDED) {
            throw new OffboardingException(ProblemType.INVALID_STATE, "The participant is already offboarded");
        }
        if (participant.isAuthority()) {
            throw new OffboardingException(ProblemType.INVALID_STATE, "The governance authority cannot be offboarded");
        }
    }

    /** Refuses a participant that is not ACTIVE or is the governance authority (forced requests). */
    public static void requireActive(ParticipantInfo participant) {
        requireNotOffboardedNorAuthority(participant);
        if (participant.status() != ParticipantStatus.ACTIVE) {
            throw new OffboardingException(ProblemType.INVALID_STATE, "The participant is not active");
        }
    }
}
