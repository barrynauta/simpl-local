package eu.europa.ec.simpl.offboarding.client;

import eu.europa.ec.simpl.offboarding.domain.AgentAnswer;
import eu.europa.ec.simpl.offboarding.domain.Deadline;
import java.util.Set;

/**
 * Tier 2 calls to participant agents (I10). Named after the catalogue library simpl-http-client, which this build
 * cannot use (D124): it needs the Simpl ephemeral proof and OCSP infrastructure that the stack does not run.
 */
public interface SimplHttpClientAdapter {

    /**
     * Asks the Contract Manager of one agent for its active contract summary.
     *
     * @param tier2Fqdn the agent host
     * @param trustedCredentialIds credential ids the agent's server certificate may have (AD-25, D135)
     * @param deadline end of the checks
     * @return the count, or not possible
     */
    AgentAnswer activeContracts(String tier2Fqdn, Set<String> trustedCredentialIds, Deadline deadline);
}
