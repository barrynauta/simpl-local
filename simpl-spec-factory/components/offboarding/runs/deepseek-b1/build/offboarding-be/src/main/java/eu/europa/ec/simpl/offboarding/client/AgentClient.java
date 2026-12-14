package eu.europa.ec.simpl.offboarding.client;

import eu.europa.ec.simpl.offboarding.client.NeighbourModels.ActiveContractSummary;
import java.util.Set;

/** The Contract Manager call on a participant agent, over Tier 2 mTLS (I10, AD-25). */
public interface AgentClient {

    /**
     * Reads the active contract summary of one agent host. Returns the summary, or null when the
     * agent could not be asked (address or certificate check failed, open circuit, no answer, an
     * error answer, or the server certificate does not bind to one of the expected credential ids).
     */
    ActiveContractSummary getActiveContractSummary(String host, Set<String> expectedCredentialIds);
}
