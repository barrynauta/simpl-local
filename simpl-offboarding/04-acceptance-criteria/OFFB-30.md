# OFFB-30: [Enabler] Every participant agent serves the active contract check behind its Tier 2 gateway
- Status: Deferred (ADR-002, proposed 7 Dec 2026)
- Type: Story
- Created: 2026-12-04
- Source: step 3 of the simpl-offboarding experiment (03-user-stories), added in round 2 of the validation (M15, 4 Dec 2026)

## Description and acceptance criteria

**As a** Governance Authority Representative (role IATTR_M),  
**I want** every participant agent to offer the active contract check,  
**so that** the check can run for every participant, and nobody stops on NOT_POSSIBLE only because its agent lacks it.

Traces to: OB-R02, OB-R08, BP-OB.02, AD-07, I10, I11, getActiveContractSummary

### How

Have every participant agent run the Contract Manager version that serves GET /v1/activeContractSummary, read its negotiations through the EDC Connector Adapter, and expose the operation behind the agent's Tier 2 gateway with its route and the ABAC rule that allows only the governance authority.

### Notes

- *Validation round 2, M15, O5:* the consumer and data provider agent charts do not list a Contract Manager today; it is deployed separately. Who runs it on every participant agent, from which version on, and who adds the route and the rule is open with the contract-billing owners and the teams that ship the agent charts (O5). Until a participant runs it, its contract check is NOT_POSSIBLE and only the forced off-boarding remains (step 2 §9). This is roll-out work for every participant, not behaviour of one component, so its criteria check the deployed agent.
- *ADR-002, proposed 7 Dec 2026:* deferred. Off-boarding moves into the participant life cycle of the Identity Provider and the Governance Authority does the pre-checks by hand, as requested in May 2026; this story comes back only with option C of ADR-002 (an event-fed read model). Its criteria are kept and retired by ADR-002.

## Acceptance criteria

All criteria below are retired by ADR-002 (proposed 7 Dec 2026): kept for option C, not live.

**AC1 (main)**  
Traces to: OB-R02, AD-07, I10, getActiveContractSummary, M15, O5  
**Given** participant agent agent-a.example runs the agent chart of the release that includes this enabler  
**When** the governance authority calls GET /v1/activeContractSummary on agent-a.example over Tier 2 with its credential and ephemeral proof  
**Then** the agent's Tier 2 gateway routes the call to its Contract Manager  
**And** the governance authority receives 200 OK with an ActiveContractSummary body

**AC2 (main)**  
Traces to: OB-R02, AD-07, I10, getActiveContractSummary, M15  
**Given** participant agent agent-a.example runs the agent chart of the release that includes this enabler  
**When** a caller whose credential and ephemeral proof do not carry the identity attribute GOVERNANCE_AUTHORITY calls GET /v1/activeContractSummary on agent-a.example  
**Then** the call is refused with 403 Forbidden and no count is returned

**AC3 (main)**  
Traces to: OB-R08, AD-09, I10, M15, O5  
**Given** participant P runs only an agent without this enabler, so its Tier 2 gateway has no route for /v1/activeContractSummary  
**When** I invoke POST /v1/participants/{participantId}/offboardings for P  
**Then** the attempt shows ACTIVE_CONTRACTS with outcome NOT_POSSIBLE and result STOPPED  
**And** a forced off-boarding can be requested for P (OFFB-25)

**AC4 (corner)**  
Traces to: AD-07, I11, M14, M15, O4  
**Given** participant agent agent-a.example runs the agent chart of the release that includes this enabler  
**When** its Contract Manager counts the negotiations  
**Then** it reads them through the EDC Connector Adapter of agent-a.example and makes no direct call to the management API of the EDC connector
