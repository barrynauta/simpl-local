# OFFB-23: [API] Contract Manager counts the active contracts of its agent
- Status: Deferred (ADR-002, proposed 7 Dec 2026)
- Type: Story
- Created: 2026-12-04
- Source: step 3 of the simpl-offboarding experiment (03-user-stories)

## Description and acceptance criteria

**As** the Offboarding service,  
**I want** each participant agent to tell me how many contracts and negotiations are still open, as counts only,  
**so that** I can verify there are none without relying on the participant's word, and no contract data leaves the agent.

Traces to: OB-R02, OB-R08, OB-R09, BP-OB.02, AD-07, AD-09, AD-18, I10, I11, getActiveContractSummary

### How

Via a Tier 2 API on each participant agent (GET /v1/activeContractSummary), get the number of agreements with a status other than TERMINATED and the number of contract negotiations of the agent's EDC connector not FINALIZED or TERMINATED, read through the EDC Connector Adapter of the agent, as the reuse catalogue asks (refined by M14); counts only, no contract content, parties or ids; 503 when the connector cannot be read, never a partial count.

### Notes

- The connector's state names still have to be confirmed with the contract owners (A5, S9). This stays open as C1 of step 4, with the contract owners; the criteria use only what A5 decided (agreements not TERMINATED, negotiations not FINALIZED or TERMINATED). Expired agreements (C2) are open as well and not checked.
- *Validation round 2, M14, M15:* the Contract Manager has no client for the connector's negotiations today (it only receives callbacks from EDC extensions), so the read through the EDC Connector Adapter is new work; whether the adapter offers the query is open with the contract-billing owners (O4). Running this operation on every participant agent, with its Tier 2 route and ABAC rule, is the enabler OFFB-30 (O5).
- *ADR-002, proposed 7 Dec 2026:* deferred. Off-boarding moves into the participant life cycle of the Identity Provider and the Governance Authority does the pre-checks by hand, as requested in May 2026; this story comes back only with option C of ADR-002 (an event-fed read model). Its criteria are kept and retired by ADR-002.

Acceptance criteria: to be written in step 4.
