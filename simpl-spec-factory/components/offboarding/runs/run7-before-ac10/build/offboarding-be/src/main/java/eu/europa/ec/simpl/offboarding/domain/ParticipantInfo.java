package eu.europa.ec.simpl.offboarding.domain;

import eu.europa.ec.simpl.offboarding.domain.Enums.CredentialStatus;
import eu.europa.ec.simpl.offboarding.domain.Enums.ParticipantStatus;
import java.util.List;
import java.util.UUID;

/** What the Offboarding service reads of a participant at the Identity Provider (getParticipant). */
public record ParticipantInfo(
        UUID id,
        String organization,
        String applicantEmail,
        boolean isAuthority,
        ParticipantStatus status,
        List<String> participantRoles,
        List<Agent> agents) {

    /** A participant agent with the status of its latest credential. */
    public record Agent(String tier2Fqdn, String credentialId, CredentialStatus credentialStatus) {}

    public boolean isProvider() {
        return participantRoles != null && participantRoles.contains("PROVIDER");
    }

    public List<Agent> agentsOrEmpty() {
        return agents == null ? List.of() : agents;
    }
}
