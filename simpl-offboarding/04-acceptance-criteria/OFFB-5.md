# OFFB-5: [API] Offboarding service checks every agent of the participant for active contracts
- Status: Draft
- Type: Story
- Created: 2026-12-04
- Source: step 3 of the simpl-offboarding experiment (03-user-stories)

## Description and acceptance criteria

**As** the Offboarding service,  
**I want** to ask every agent of the participant whether it still has active contracts,  
**so that** the governance authority checks this itself, and not on the participant's word.

Traces to: OB-R02, OB-R09, OB-R14, BP-OB.02, AD-07, AD-09, AD-18, AD-19, AD-20, I3, I10, offboardParticipant, getParticipant, getActiveContractSummary, O1

### How

Read the agents of the participant with their Tier 2 FQDN from the Identity Provider and ask the Contract Manager on every agent, over Tier 2 mTLS with the governance authority's credential, for its active contract summary; the check is PASSED when every agent reports 0 agreements and 0 negotiations, FAILED with the total count otherwise, and NOT_APPLICABLE for a participant that never held a credential.

### Notes

- The NOT_APPLICABLE case is the approved assumption A18 of step 2; "never held a credential" means no recorded agent and no credential in any status (step 2 AD-09, added after S10).
- *Step 4, C3, C4; refined by O1, assumed 5 Dec 2026:* only the agents whose latest credential is VALID are asked; an agent whose latest credential is SUSPENDED cannot be reached over mTLS, and an agent with only REVOKED or EXPIRED credentials cannot act over Tier 2, so neither is asked. When one agent reports active contracts and another cannot be asked, the check is NOT_POSSIBLE without a count, because the count would be incomplete.
- *Validation, decisions 3 and 5:* a recorded agent that is not asked (its latest credential is SUSPENDED, REVOKED or EXPIRED), or a participant with a credential in any status and no agent left to ask, makes the check NOT_POSSIBLE; it never passes on the other agents alone. The way out is the forced off-boarding of OFFB-25 and OFFB-26. An agent whose latest credential is SUSPENDED is not asked: a suspended certificate does not pass mTLS (O1, assumed 5 Dec 2026, to be checked with the IAA owners before go-live). A participant whose agent was suspended before the off-boarding therefore stops on NOT_POSSIBLE and can only leave through the forced off-boarding. The checks run before the off-boarding suspends anything, so its own suspension does not affect them (AD-03, AD-23).
- *Validation round 2, m15, M16:* each agent in the participant read carries the status of its latest credential (credentialStatus), so the agents to ask are picked without a join. Before each call the host name and address are checked and the agent's server certificate must be one of the participant's own credentials (AD-25, V4 proposed); see OFFB-7.
- *Factory run 1, A28, A40, 5 Dec 2026:* at most 20 agents whose latest credential is VALID are asked (configuration, 20 by default), in the order of the agent list; with more, the check is NOT_POSSIBLE for the rest, so such a participant can only leave through the forced off-boarding (AC13). To tell NOT_APPLICABLE from NOT_POSSIBLE the credential list is read for every status with the same call and the same exchanged operator token, never a second scope (A40).

## Acceptance criteria

**AC1 (main)**  
Traces to: OB-R02, BP-OB.02, AD-07, AD-19, I3, I10, getParticipant, getActiveContractSummary  
**Given** participant P is ACTIVE and the Identity Provider lists one agent of P with tier2Fqdn agent-a.example  
**And** the Contract Manager at agent-a.example reports 0 agreements and 0 negotiations  
**When** I invoke POST /v1/participants/{participantId}/offboardings for P  
**Then** the Offboarding service calls GET /v1/activeContractSummary at agent-a.example over Tier 2 mTLS  
**And** the attempt shows ACTIVE_CONTRACTS with outcome PASSED and no activeCount

**AC2 (main)**  
Traces to: OB-R02, OB-R09, Q3, AD-07, getActiveContractSummary  
**Given** participant P is ACTIVE with one agent  
**And** its Contract Manager reports 2 agreements and 1 negotiation  
**When** I invoke POST /v1/participants/{participantId}/offboardings for P  
**Then** the attempt shows ACTIVE_CONTRACTS with outcome FAILED and activeCount 3  
**And** result is STOPPED

**AC3 (main)**  
Traces to: OB-R09, Q3, AD-07, getActiveContractSummary  
**Given** participant P is ACTIVE with one agent  
**And** its Contract Manager reports 0 agreements and 1 negotiation  
**When** I invoke POST /v1/participants/{participantId}/offboardings for P  
**Then** the attempt shows ACTIVE_CONTRACTS with outcome FAILED and activeCount 1, because a negotiation still in progress counts as active

**AC4 (main)**  
Traces to: OB-R02, OB-R08, OB-R14, AD-07, AD-09, AD-19, I10, C4, decision 3, O1  
**Given** participant P is ACTIVE with two agents whose latest credential is VALID, agent-a.example reporting 0 agreements and 0 negotiations and agent-b.example reporting 2 agreements and 0 negotiations  
**And** a third recorded agent agent-c.example whose latest credential is SUSPENDED, REVOKED or EXPIRED  
**When** I invoke POST /v1/participants/{participantId}/offboardings for P  
**Then** the Offboarding service calls the Contract Manager of agent-a.example and agent-b.example, and not of agent-c.example  
**And** the attempt shows ACTIVE_CONTRACTS with outcome NOT_POSSIBLE and no activeCount, because agent-c.example was not asked  
**And** result is STOPPED  
**And** with agent-c.example removed from the Given, the outcome is FAILED with activeCount 2, the total over all agents

**AC5 (main)**  
Traces to: OB-R14, Q9, AD-07  
**Given** participant P is ACTIVE with participantRoles CONSUMER only  
**When** I invoke POST /v1/participants/{participantId}/offboardings for P  
**Then** the contract check runs on every agent of P, as for a provider

**AC6 (main)**  
Traces to: OB-R08, A18, AD-09, S10, I5, A40  
**Given** participant P is ACTIVE, the Identity Provider lists no agent of P, and lists no credential of P in any status (VALID, SUSPENDED, REVOKED or EXPIRED)  
**When** I invoke POST /v1/participants/{participantId}/offboardings for P  
**Then** no Contract Manager is called  
**And** the Offboarding service has read the credential list of P for each of the statuses VALID, SUSPENDED, REVOKED and EXPIRED with the same exchanged operator token (A40)  
**And** the attempt shows ACTIVE_CONTRACTS with outcome NOT_APPLICABLE

**AC7 (main)**  
Traces to: OB-R08, AD-09, AD-19  
**Given** participant P is ACTIVE, the Identity Provider lists no agent of P, but lists at least one credential of P in any status (for example one EXPIRED credential)  
**When** I invoke POST /v1/participants/{participantId}/offboardings for P  
**Then** the attempt shows ACTIVE_CONTRACTS with outcome NOT_POSSIBLE  
**And** result is STOPPED

**AC8 (corner)**  
Traces to: AD-07, SEC-06, SEC-20, I10, OB-R02, m6  
**Given** participant P is ACTIVE with one agent  
**When** the Offboarding service calls GET /v1/activeContractSummary on that agent  
**Then** the call is authenticated with the governance authority's own Tier 2 credential (mTLS and ephemeral proof)  
**And** the operator's Tier 1 token is not sent to the participant agent

**AC9 (corner)**  
Traces to: AD-18, A21, OB-R13  
**Given** the Contract Manager of an agent of P reports active agreements and negotiations  
**When** the attempt is recorded  
**Then** the attempt holds only the outcome and activeCount for ACTIVE_CONTRACTS  
**And** it holds no agreement or negotiation ids, contents or counterparties

**AC10 (main)**  
Traces to: OB-R02, OB-R08, AD-09, AD-19, AD-20, C4, decision 3, decision 5, O1  
**Given** participant P is ACTIVE with one recorded agent agent-a.example whose latest credential is SUSPENDED (suspended before the off-boarding)  
**When** I invoke POST /v1/participants/{participantId}/offboardings for P  
**Then** no Contract Manager is called, because a suspended certificate does not pass mTLS  
**And** the attempt shows ACTIVE_CONTRACTS with outcome NOT_POSSIBLE and no activeCount  
**And** result is STOPPED and P stays ACTIVE, so only the forced off-boarding of OFFB-25 remains  
**And** this criterion rests on the assumed answer to O1 (5 Dec 2026), to be checked with the IAA owners before go-live

**AC11 (main)**  
Traces to: OB-R02, OB-R08, AD-09, AD-19, C4, decision 3  
**Given** participant P is ACTIVE and every recorded agent of P has a latest credential that is REVOKED or EXPIRED  
**When** I invoke POST /v1/participants/{participantId}/offboardings for P  
**Then** no Contract Manager is called  
**And** the attempt shows ACTIVE_CONTRACTS with outcome NOT_POSSIBLE, not PASSED, because no agent is left to ask  
**And** result is STOPPED and P stays ACTIVE

**AC12 (corner)**  
Traces to: OB-R02, AD-03, AD-23, C4, O1  
**Given** participant P is ACTIVE with one agent agent-a.example whose latest credential is VALID  
**And** the Contract Manager at agent-a.example reports 0 agreements and 0 negotiations  
**When** I invoke POST /v1/participants/{participantId}/offboardings for P  
**Then** the Offboarding service calls GET /v1/activeContractSummary at agent-a.example before it sends any PATCH with SUSPENDED for a credential of P  
**And** the attempt shows ACTIVE_CONTRACTS with outcome PASSED, because the suspension of the off-boarding comes after the checks

**AC13 (corner)**  
Traces to: OB-R02, OB-R08, AD-09, AD-20, I10, A28  
**Given** participant P is ACTIVE with 21 agents whose latest credential is VALID, and every Contract Manager of P reports 0 agreements and 0 negotiations  
**When** I invoke POST /v1/participants/{participantId}/offboardings for P  
**Then** the Contract Managers of the first 20 agents in the order of the agent list are called, and the 21st is not  
**And** the attempt shows ACTIVE_CONTRACTS with outcome NOT_POSSIBLE and result STOPPED, so P can only leave through the forced off-boarding
