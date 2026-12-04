# OFFB-5: [API] Offboarding service checks every agent of the participant for active contracts
- Status: Draft
- Type: Story
- Created: 2026-12-04
- Source: step 3 of the simpl-offboarding experiment (03-user-stories)

## Description and acceptance criteria

**As**

the Offboarding service

**I want** to

read the agents of the participant with their Tier 2 FQDN from the Identity Provider and ask the Contract Manager on every agent, over Tier 2 mTLS with the governance authority's credential, for its active contract summary; the check is PASSED when every agent reports 0 agreements and 0 negotiations, FAILED with the total count otherwise, and NOT_APPLICABLE for a participant that never held a credential

**So that**

the governance authority verifies itself, and not on the participant's word, that the participant is no longer party to any running contract or open negotiation.

Note: The NOT_APPLICABLE case is the approved assumption A18 of step 2; "never held a credential" means no recorded agent and no credential in any status (step 2 AD-09, added after S10).

Note (step 4, C3, C4): only the agents whose latest credential is VALID or SUSPENDED are asked; an agent with only REVOKED or EXPIRED credentials cannot act over Tier 2 and is not asked. When one agent reports active contracts and another cannot be asked, the check is NOT_POSSIBLE without a count, because the count would be incomplete.

Note (validation, decisions 3 and 5): a recorded agent that is not asked (its latest credential is REVOKED or EXPIRED), or a participant with a credential in any status and no agent left to ask, makes the check NOT_POSSIBLE; it never passes on the other agents alone. The way out is the forced off-boarding of OFFB-25 and OFFB-26. An agent whose latest credential is SUSPENDED is asked like a VALID one; that a suspended certificate passes mTLS is to be confirmed with the IAA owners (O1).

Note (validation round 2, m15, M16): each agent in the participant read carries the status of its latest credential (credentialStatus), so the agents to ask are picked without a join. Before each call the host name and address are checked and the agent's server certificate must be one of the participant's own credentials (AD-25, V4 proposed); see OFFB-7.

Traces to: OB-R02, OB-R09, OB-R14, BP-OB.02, AD-07, AD-09, AD-18, AD-19, AD-20, I3, I10, offboardParticipant, getParticipant, getActiveContractSummary

Acceptance criteria: to be written in step 4.
