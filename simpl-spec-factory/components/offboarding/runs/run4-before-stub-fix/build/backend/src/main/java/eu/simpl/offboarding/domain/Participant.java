package eu.simpl.offboarding.domain;

import eu.simpl.offboarding.domain.Types.CredentialStatus;
import eu.simpl.offboarding.domain.Types.ParticipantRole;
import eu.simpl.offboarding.domain.Types.ParticipantStatus;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** The participant as read from the Identity Provider (getParticipant, I3). */
public record Participant(UUID id, String organization, String applicantEmail, boolean isAuthority,
                          ParticipantStatus status, Set<ParticipantRole> roles, List<Agent> agents) {

    public Participant {
        roles = roles == null || roles.isEmpty() ? Set.of(ParticipantRole.PROVIDER, ParticipantRole.CONSUMER) : Set.copyOf(roles);
        agents = agents == null ? List.of() : List.copyOf(agents);
    }

    /** A participant agent with its Tier 2 host name and the status of its latest credential. */
    public record Agent(String tier2Fqdn, String credentialId, CredentialStatus credentialStatus) {
    }

    /** True when the resource description check applies (provider, or role unclear, AD-22). */
    public boolean isProvider() {
        return roles.contains(ParticipantRole.PROVIDER);
    }
}
