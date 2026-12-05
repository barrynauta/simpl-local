# OFFB-30: [Enabler] Every participant agent serves the active contract check behind its Tier 2 gateway
- Status: Draft
- Type: Story
- Created: 2026-12-04
- Source: simpl-offboarding/04-acceptance-criteria/OFFB-30.md at commit e9fc2ce7 (step 3 story with its step 4 criteria); criteria markup converted for the spec factory on 5 Dec 2026, words unchanged

## Description and acceptance criteria

**As**

the Governance Authority Representative with role IATTR_M

**I want** to

have every participant agent run the Contract Manager version that serves GET /v1/activeContractSummary, read its negotiations through the EDC Connector Adapter, and expose the operation behind the agent's Tier 2 gateway with its route and the ABAC rule that allows only the governance authority

**So that**

the contract check can be performed for every participant, and no participant stops on NOT_POSSIBLE only because its agent lacks the operation.

Note (validation round 2, M15, O5): the consumer and data provider agent charts do not list a Contract Manager today; it is deployed separately. Who runs it on every participant agent, from which version on, and who adds the route and the rule is open with the contract-billing owners and the teams that ship the agent charts (O5). Until a participant runs it, its contract check is NOT_POSSIBLE and only the forced off-boarding remains (step 2 §9). This is roll-out work for every participant, not behaviour of one component, so its criteria check the deployed agent.

Traces to: OB-R02, OB-R08, BP-OB.02, AD-07, I10, I11, getActiveContractSummary

Acceptance Criteria:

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
