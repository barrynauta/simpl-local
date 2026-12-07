# OFFB-24: [API] Only the governance authority may ask a Contract Manager for its active contracts
- Status: Deferred (ADR-002, proposed 7 Dec 2026)
- Type: Story
- Created: 2026-12-04
- Source: step 3 of the simpl-offboarding experiment (03-user-stories)

## Description and acceptance criteria

**As a** participant of the data space,  
**I want** only the governance authority of my data space to see how many active contracts I have,  
**so that** other participants cannot learn it.

Traces to: OB-R02, BP-OB.02, AD-07, AD-18, I10, getActiveContractSummary

### How

Have my Contract Manager answer the active contract check only to the governance authority of my data space, identified over Tier 2 mTLS with the ephemeral proof (ABAC on the participant side), and refuse every other caller.

### Notes

- *Step 4, C23:* the governance authority is recognised by the participant type GOVERNANCE_AUTHORITY that its own Tier 2 credential carries (step 2 AD-07).
- *Validation, decision 11, refines C23:* the governance authority is recognised by GOVERNANCE_AUTHORITY, a built-in identity attribute of the Security Attributes Provider that only the governance authority holds and that cannot be assigned to anyone else. That the ephemeral proof carries it is assumed (O2, 5 Dec 2026); it is to be checked with the IAA owners before go-live.
- *ADR-002, proposed 7 Dec 2026:* deferred. Off-boarding moves into the participant life cycle of the Identity Provider and the Governance Authority does the pre-checks by hand, as requested in May 2026; this story comes back only with option C of ADR-002 (an event-fed read model). Its criteria are kept and retired by ADR-002.

## Acceptance criteria

All criteria below are retired by ADR-002 (proposed 7 Dec 2026): kept for option C, not live.

**AC1 (main)**  
Traces to: OB-R02, AD-07, I10, getActiveContractSummary, C23, decision 11, O2  
**Given** the caller presents the governance authority's valid Tier 2 certificate over mTLS with a valid ephemeral proof that carries the built-in identity attribute GOVERNANCE_AUTHORITY  
**When** it invokes GET /v1/activeContractSummary on my agent  
**Then** it receives a 200 OK response with the counts

**AC2 (main)**  
Traces to: AD-07, AD-18, getActiveContractSummary, C23, decision 11  
**Given** the caller is another participant of the data space with a valid Tier 2 certificate and ephemeral proof that carries other identity attributes (for example DATA_PROVIDER and DATA_CONSUMER) but not GOVERNANCE_AUTHORITY  
**When** it invokes GET /v1/activeContractSummary on my agent  
**Then** it receives a 403 Forbidden response with problem type urn:problem-type:simpl:contractManager:accessDenied  
**And** the answer holds no count

**AC3 (main)**  
Traces to: AD-07, getActiveContractSummary, m30  
**Given** a component test that calls the Contract Manager directly, without the agent's Tier 2 gateway, with no client certificate or no ephemeral proof  
**When** it invokes GET /v1/activeContractSummary on my agent  
**Then** the Contract Manager answers 401 Unauthorized with problem type urn:problem-type:simpl:contractManager:authenticationRequired  
**And** no count is returned

**AC4 (corner)**  
Traces to: AD-07, SEC-17, getActiveContractSummary, m30  
**Given** the caller's Tier 2 certificate is revoked  
**When** it invokes GET /v1/activeContractSummary on my agent through its Tier 2 gateway  
**Then** the TLS handshake fails at the gateway because the OCSP check reports the certificate as revoked, the Contract Manager is not reached and no count is returned

**AC5 (corner)**  
Traces to: AD-07, getActiveContractSummary, m30  
**Given** the caller presents an ephemeral proof that is expired or not signed by the governance authority  
**When** it invokes GET /v1/activeContractSummary on my agent through its Tier 2 gateway  
**Then** the gateway refuses the call with 401 Unauthorized before the Contract Manager is reached, and no count is returned
