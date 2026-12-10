package eu.europa.ec.simpl.offboarding.service;

import eu.europa.ec.simpl.offboarding.domain.AgentResult;
import eu.europa.ec.simpl.offboarding.domain.Credential;
import eu.europa.ec.simpl.offboarding.domain.Enums.CredentialStatus;
import eu.europa.ec.simpl.offboarding.domain.Enums.ParticipantStatus;
import eu.europa.ec.simpl.offboarding.domain.ParticipantInfo;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** The neighbours of the Offboarding service, as interfaces the flow depends on (CODE-11). */
public final class Ports {
    private Ports() {}

    /** Identity Provider Tier 1 (I3 to I6). */
    public interface IdentityProvider {
        /** Empty when the participant does not exist (404). */
        Optional<ParticipantInfo> getParticipant(UUID participantId, Deadline deadline);

        ParticipantStatus getStatus(UUID participantId, Deadline deadline);

        void setStatus(UUID participantId, ParticipantStatus status, Deadline deadline);

        List<Credential> listCredentials(
                UUID participantId, CredentialStatus status, String exchangedToken, Deadline deadline);

        CredentialStatus readCredential(String credentialId, String exchangedToken, Deadline deadline);

        void updateCredential(
                String credentialId, CredentialStatus status, String reason, String exchangedToken, Deadline deadline);
    }

    /** Catalogue count of active resource descriptions (I8). */
    public interface Catalogue {
        int activeResourceDescriptions(UUID participantId, Deadline deadline);
    }

    /** Contract Manager of a participant agent over Tier 2 mTLS (I10). */
    public interface Agents {
        AgentResult activeContracts(String tier2Fqdn, Set<String> participantCredentialIds, Deadline deadline);
    }

    /** Onboarding: the recorded Tier 1 user ids (I14). */
    public interface Onboarding {
        List<String> tier1UserIds(UUID participantId, Deadline deadline);
    }

    /** Users and Roles (I13). */
    public interface UsersRoles {
        /** Empty when the user is not known (404). */
        Optional<Map<String, Object>> getUser(String userId, String operatorId, Deadline deadline);

        void putUser(String userId, Map<String, Object> user, String operatorId, Deadline deadline);
    }

    /** Tokens for the outgoing calls. */
    public interface Tokens {
        /** An operator token exchanged for one with the Identity Provider's audience (O6). */
        String exchange(Object operatorToken);
    }
}
