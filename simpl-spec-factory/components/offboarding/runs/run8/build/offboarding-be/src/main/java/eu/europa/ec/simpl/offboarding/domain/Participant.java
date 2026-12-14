package eu.europa.ec.simpl.offboarding.domain;

import java.util.List;
import java.util.UUID;

/**
 * The participant as the Identity Provider answers it (getParticipant, I3).
 *
 * @param id participant id
 * @param organization organisation name
 * @param applicantEmail registered contact address, may be null
 * @param authority whether it is the governance authority
 * @param status life-cycle status
 * @param roles PROVIDER and/or CONSUMER
 * @param agents recorded agents in the order of the answer
 */
public record Participant(
        UUID id,
        String organization,
        String applicantEmail,
        boolean authority,
        ParticipantStatus status,
        List<String> roles,
        List<Agent> agents) {

    /** A consumer only is not asked for resource descriptions (OB-R14). */
    public boolean consumerOnly() {
        return roles.size() == 1 && roles.contains("CONSUMER");
    }

    /**
     * An agent of the participant (AD-19).
     *
     * @param tier2Fqdn host name of the agent's Tier 2 gateway
     * @param credentialId latest credential issued for the agent
     * @param credentialStatus status of that credential
     */
    public record Agent(String tier2Fqdn, String credentialId, String credentialStatus) {
        public boolean valid() {
            return "VALID".equals(credentialStatus);
        }
    }
}
