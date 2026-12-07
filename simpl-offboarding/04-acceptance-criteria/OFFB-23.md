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

## Acceptance criteria

All criteria below are retired by ADR-002 (proposed 7 Dec 2026): kept for option C, not live.

**AC1 (main)**  
Traces to: OB-R02, OB-R09, A5, AD-07, getActiveContractSummary  
**Given** the Contract Manager of an agent stores one agreement each with status INITIATED, CREATED, FINALIZING and FINALIZED, and two with status TERMINATED  
**And** the agent's EDC connector holds no negotiation in progress  
**When** the governance authority invokes GET /v1/activeContractSummary  
**Then** it receives a 200 OK response with agreements 4, negotiations 0 and countedAt

**AC2 (main)**  
Traces to: OB-R02, OB-R09, A5, AD-07, I11, getActiveContractSummary  
**Given** the agent's EDC connector holds two contract negotiations in a state other than FINALIZED or TERMINATED, one FINALIZED and one TERMINATED (only the A5 rule is tested; the state names stay open with the contract owners, C1)  
**And** the Contract Manager stores no agreement that is not TERMINATED  
**When** the governance authority invokes GET /v1/activeContractSummary  
**Then** it receives a 200 OK response with agreements 0 and negotiations 2

**AC3 (main)**  
Traces to: OB-R02, AD-07, getActiveContractSummary  
**Given** the agent has no agreement and no negotiation, or only TERMINATED ones and FINALIZED negotiations  
**When** the governance authority invokes GET /v1/activeContractSummary  
**Then** it receives a 200 OK response with agreements 0 and negotiations 0

**AC4 (main)**  
Traces to: OB-R08, AD-09, getActiveContractSummary  
**Given** the agent's EDC connector cannot be read through the EDC Connector Adapter (for example the adapter answers an error)  
**When** the governance authority invokes GET /v1/activeContractSummary  
**Then** it receives a 503 Service Unavailable response with problem type urn:problem-type:simpl:contractManager:dependencyUnavailable  
**And** the answer holds no count

**AC5 (main)**  
Traces to: OB-R08, AD-09, getActiveContractSummary  
**Given** the agent's EDC connector does not answer in time  
**When** the governance authority invokes GET /v1/activeContractSummary  
**Then** it receives a 504 Gateway Timeout response with problem type urn:problem-type:simpl:contractManager:dependencyTimeout  
**And** the answer holds no count

**AC6 (corner)**  
Traces to: OB-R08, getActiveContractSummary  
**Given** the agreement store of the Contract Manager cannot be read  
**When** the governance authority invokes GET /v1/activeContractSummary  
**Then** it receives a 503 Service Unavailable response with problem type urn:problem-type:simpl:contractManager:dependencyUnavailable

**AC7 (corner)**  
Traces to: AD-18, A21, getActiveContractSummary  
**Given** the agent has active agreements and negotiations  
**When** the governance authority invokes GET /v1/activeContractSummary  
**Then** the body has exactly the members agreements, negotiations and countedAt  
**And** it holds no agreement or negotiation id, content or counterparty

**AC8 (corner)**  
Traces to: AD-07, getActiveContractSummary  
**Given** the agent has agreements and negotiations  
**When** the governance authority invokes GET /v1/activeContractSummary  
**Then** no agreement or negotiation changes state because of the call

**AC9 (corner)**  
Traces to: AD-07  
**Given** the Contract Manager runs in PROVIDER mode on one agent and in CONSUMER mode on another  
**When** the governance authority invokes GET /v1/activeContractSummary on each  
**Then** both answer the operation with their own counts

**AC10 (corner)**  
Traces to: getActiveContractSummary  
**Given** the governance authority calls with an Accept header that allows neither application/json nor application/problem+json  
**When** it invokes GET /v1/activeContractSummary  
**Then** it receives a 406 Not Acceptable response with problem type urn:problem-type:simpl:contractManager:notAcceptable

**AC11 (corner)**  
Traces to: getActiveContractSummary  
**Given** an unexpected error occurs in the Contract Manager  
**When** the governance authority invokes GET /v1/activeContractSummary  
**Then** it receives a 500 Internal Server Error response with problem type urn:problem-type:simpl:contractManager:internalError and no count

**AC12 (corner)**  
Traces to: AD-15, D4, getActiveContractSummary, m31  
**Given** any call to GET /v1/activeContractSummary that the service itself refuses with a 4xx or 5xx status  
**When** I read the answer  
**Then** its content type is application/problem+json and the body has exactly the members type, title, status, detail and instance, with a type starting urn:problem-type:simpl:contractManager:
