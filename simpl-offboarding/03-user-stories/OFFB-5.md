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

Note (step 4, C3, C4; refined by O1, assumed 5 Dec 2026): only the agents whose latest credential is VALID are asked; an agent whose latest credential is SUSPENDED cannot be reached over mTLS, and an agent with only REVOKED or EXPIRED credentials cannot act over Tier 2, so neither is asked. When one agent reports active contracts and another cannot be asked, the check is NOT_POSSIBLE without a count, because the count would be incomplete.

Note (validation, decisions 3 and 5): a recorded agent that is not asked (its latest credential is SUSPENDED, REVOKED or EXPIRED), or a participant with a credential in any status and no agent left to ask, makes the check NOT_POSSIBLE; it never passes on the other agents alone. The way out is the forced off-boarding of OFFB-25 and OFFB-26. An agent whose latest credential is SUSPENDED is not asked: a suspended certificate does not pass mTLS (O1, assumed 5 Dec 2026, to be checked with the IAA owners before go-live). A participant whose agent was suspended before the off-boarding therefore stops on NOT_POSSIBLE and can only leave through the forced off-boarding. The checks run before the off-boarding suspends anything, so its own suspension does not affect them (AD-03, AD-23).

Note (validation round 2, m15, M16): each agent in the participant read carries the status of its latest credential (credentialStatus), so the agents to ask are picked without a join. Before each call the host name and address are checked and the agent's server certificate must be one of the participant's own credentials (AD-25, V4 proposed); see OFFB-7.

Note (factory run 1, A28, A40, 5 Dec 2026): at most 20 agents whose latest credential is VALID are asked (configuration, 20 by default), in the order of the agent list; with more, the check is NOT_POSSIBLE for the rest, so such a participant can only leave through the forced off-boarding (AC13). To tell NOT_APPLICABLE from NOT_POSSIBLE the credential list is read for every status with the same call and the same exchanged operator token, never a second scope (A40).

Traces to: OB-R02, OB-R09, OB-R14, BP-OB.02, AD-07, AD-09, AD-18, AD-19, AD-20, I3, I10, offboardParticipant, getParticipant, getActiveContractSummary, O1

Acceptance criteria: to be written in step 4.
