# OFFB-30: [Enabler] Every participant agent serves the active contract check behind its Tier 2 gateway
- Status: Deferred (ADR-002, proposed 7 Dec 2026)
- Type: Story
- Created: 2026-12-04
- Source: step 3 of the simpl-offboarding experiment (03-user-stories), added in round 2 of the validation (M15, 4 Dec 2026)

## Description and acceptance criteria

**As**

the Governance Authority Representative with role IATTR_M

**I want** to

have every participant agent run the Contract Manager version that serves GET /v1/activeContractSummary, read its negotiations through the EDC Connector Adapter, and expose the operation behind the agent's Tier 2 gateway with its route and the ABAC rule that allows only the governance authority

**So that**

the contract check can be performed for every participant, and no participant stops on NOT_POSSIBLE only because its agent lacks the operation.

Note (validation round 2, M15, O5): the consumer and data provider agent charts do not list a Contract Manager today; it is deployed separately. Who runs it on every participant agent, from which version on, and who adds the route and the rule is open with the contract-billing owners and the teams that ship the agent charts (O5). Until a participant runs it, its contract check is NOT_POSSIBLE and only the forced off-boarding remains (step 2 §9). This is roll-out work for every participant, not behaviour of one component, so its criteria check the deployed agent.

Traces to: OB-R02, OB-R08, BP-OB.02, AD-07, I10, I11, getActiveContractSummary

Note (ADR-002, proposed 7 Dec 2026): deferred. Off-boarding moves into the participant life cycle of the Identity Provider and the Governance Authority does the pre-checks by hand, as requested in May 2026; this story comes back only with option C of ADR-002 (an event-fed read model). Its criteria are kept and retired by ADR-002.

Acceptance criteria: to be written in step 4.
