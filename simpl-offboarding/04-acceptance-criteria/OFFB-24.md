# OFFB-24: [API] Only the governance authority may ask a Contract Manager for its active contracts
- Status: Draft
- Type: Story
- Created: 2026-12-04
- Source: step 3 of the simpl-offboarding experiment (03-user-stories)

## Description and acceptance criteria

**As a**

Participant of the data space

**I want** to

have my Contract Manager answer the active contract check only to the governance authority of my data space, identified over Tier 2 mTLS with the ephemeral proof (ABAC on the participant side), and refuse every other caller

**So that**

other participants cannot learn how many contracts I have.

Note (step 4, C23): the governance authority is recognised by the participant type GOVERNANCE_AUTHORITY that its own Tier 2 credential carries (step 2 AD-07).

Note (validation, decision 11, refines C23): the governance authority is recognised by GOVERNANCE_AUTHORITY, a built-in identity attribute of the Security Attributes Provider that only the governance authority holds and that cannot be assigned to anyone else. Whether the ephemeral proof carries it is to be confirmed with the IAA owners before step 6 (O2).

Traces to: OB-R02, BP-OB.02, AD-07, AD-18, I10, getActiveContractSummary

Acceptance Criteria:

**AC1** (main)
Traces to: OB-R02, AD-07, I10, getActiveContractSummary, C23, decision 11, O2
# GIVEN the caller presents the governance authority's valid Tier 2 certificate over mTLS with a valid ephemeral proof that carries the built-in identity attribute GOVERNANCE_AUTHORITY\
**When** it invokes GET /v1/activeContractSummary on my agent\
**Then** it receives a 200 OK response with the counts

**AC2** (main)
Traces to: AD-07, AD-18, getActiveContractSummary, C23, decision 11
# GIVEN the caller is another participant of the data space with a valid Tier 2 certificate and ephemeral proof that carries other identity attributes (for example DATA_PROVIDER and DATA_CONSUMER) but not GOVERNANCE_AUTHORITY\
**When** it invokes GET /v1/activeContractSummary on my agent\
**Then** it receives a 403 Forbidden response with problem type urn:problem-type:simpl:contractManager:accessDenied\
**And** the answer holds no count

**AC3** (main)
Traces to: AD-07, getActiveContractSummary
# GIVEN the caller presents no client certificate or no ephemeral proof\
**When** it invokes GET /v1/activeContractSummary on my agent\
**Then** the call is refused: 401 Unauthorized with problem type urn:problem-type:simpl:contractManager:authenticationRequired when the request reaches the Contract Manager\
**And** no count is returned

**AC4** (corner)
Traces to: AD-07, SEC-17, getActiveContractSummary
# GIVEN the caller's Tier 2 certificate is revoked\
**When** it invokes GET /v1/activeContractSummary on my agent\
**Then** the call is refused with 401 Unauthorized and no count is returned

**AC5** (corner)
Traces to: AD-07, getActiveContractSummary
# GIVEN the caller presents an ephemeral proof that is expired or not signed by the governance authority\
**When** it invokes GET /v1/activeContractSummary on my agent\
**Then** the call is refused with 401 Unauthorized and no count is returned
