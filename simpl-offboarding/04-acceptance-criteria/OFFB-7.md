# OFFB-7: [API] A check that cannot be performed stops the off-boarding
- Status: Draft
- Type: Story
- Created: 2026-12-04
- Source: step 3 of the simpl-offboarding experiment (03-user-stories)

## Description and acceptance criteria

**As**

the Offboarding service

**I want** to

treat a check as NOT_POSSIBLE when its call times out, answers 5xx, fails the TLS handshake, hits an open circuit breaker, or when an agent of the participant cannot be reached, after a bounded retry for transient errors within the time limits (proposed in A22: 10 seconds per agent call, two retries, a circuit breaker per agent, at most 60 seconds for the whole off-boarding)

**So that**

the off-boarding fails closed and never revokes a participant whose contracts or publications could not be verified.

Note (step 4, C5, C6, C7): any answer other than 200 with a valid body makes the check NOT_POSSIBLE, a 4xx answer and a malformed body included. Only a timeout, a connection failure and the answers 502, 503 and 504 are retried. All agents and the Catalogue are called in parallel; a check still without an answer when the 60 seconds are reached is NOT_POSSIBLE and the attempt ends STOPPED.

Note (validation, decision 9): the Catalogue's 409 for a participant id it cannot translate to an issuer id is one more answer that makes the resource description check NOT_POSSIBLE.

Traces to: OB-R08, BP-OB.02, BP-OB.03, BP-OB.04, AD-09, I8, I10, offboardParticipant

Acceptance Criteria:

**AC1** (main)
Traces to: OB-R08, BP-OB.02, BP-OB.04, AD-09, A22, I10
# GIVEN participant P is ACTIVE with one agent whose Contract Manager does not answer within 10 seconds, on the first call nor on the two retries\
**When** I invoke POST /v1/participants/{participantId}/offboardings for P\
**Then** the attempt shows ACTIVE_CONTRACTS with outcome NOT_POSSIBLE\
**And** result is STOPPED and P stays ACTIVE

**AC2** (main)
Traces to: OB-R08, BP-OB.03, BP-OB.04, AD-09, I8
# GIVEN participant P is an ACTIVE provider and the Catalogue answers 503 on the first call and on both retries\
**When** I invoke POST /v1/participants/{participantId}/offboardings for P\
**Then** the attempt shows ACTIVE_RESOURCE_DESCRIPTIONS with outcome NOT_POSSIBLE\
**And** result is STOPPED and P stays ACTIVE

**AC3** (main)
Traces to: OB-R08, AD-09, AD-19, A2, C3
# GIVEN participant P is ACTIVE with two agents\
**And** the Contract Manager of agent-a.example reports 1 agreement and 0 negotiations\
**And** agent-b.example cannot be reached (connection refused or host name not resolved)\
**When** I invoke POST /v1/participants/{participantId}/offboardings for P\
**Then** the attempt shows ACTIVE_CONTRACTS with outcome NOT_POSSIBLE and no activeCount, because the count would be incomplete\
**And** result is STOPPED

**AC4** (corner)
Traces to: OB-R08, AD-09
# GIVEN the TLS handshake with an agent of participant P fails (for example its server certificate is not trusted)\
**When** I invoke POST /v1/participants/{participantId}/offboardings for P\
**Then** the attempt shows ACTIVE_CONTRACTS with outcome NOT_POSSIBLE

**AC5** (corner)
Traces to: OB-R08, AD-09, ARCH-34
# GIVEN the circuit breaker for an agent of participant P is open\
**When** I invoke POST /v1/participants/{participantId}/offboardings for P\
**Then** the Offboarding service makes no call to that agent\
**And** the attempt shows ACTIVE_CONTRACTS with outcome NOT_POSSIBLE

**AC6** (corner)
Traces to: OB-R08, AD-09, getActiveContractSummary, C7
# GIVEN the Contract Manager of an agent of participant P answers 500 internalError (not retried), or 504 dependencyTimeout on every try\
**When** I invoke POST /v1/participants/{participantId}/offboardings for P\
**Then** the attempt shows ACTIVE_CONTRACTS with outcome NOT_POSSIBLE

**AC7** (corner)
Traces to: OB-R08, AD-09, C5
# GIVEN the Contract Manager of an agent of participant P answers 401 or 403, or answers 200 with a body that does not match ActiveContractSummary (for example a missing negotiations member or a negative count)\
**When** I invoke POST /v1/participants/{participantId}/offboardings for P\
**Then** the attempt shows ACTIVE_CONTRACTS with outcome NOT_POSSIBLE, because the check could not be performed

**AC8** (corner)
Traces to: A22, ARCH-33
# GIVEN the Contract Manager of the only agent of participant P times out on the first call and answers 0 agreements and 0 negotiations on the first retry\
**When** I invoke POST /v1/participants/{participantId}/offboardings for P\
**Then** the attempt shows ACTIVE_CONTRACTS with outcome PASSED

**AC9** (corner)
Traces to: A22, ARCH-33, C7
# GIVEN the Contract Manager of an agent of participant P keeps timing out, or keeps answering 502, 503 or 504\
**When** I invoke POST /v1/participants/{participantId}/offboardings for P\
**Then** the Offboarding service calls that agent at most three times in this attempt (one call and two retries)\
**And** when the agent instead answers 500, 401, 403 or another 4xx, or the TLS handshake fails, it is called once and not retried

**AC10** (corner)
Traces to: A22, AD-09, C6
# GIVEN participant P is an ACTIVE provider with two agents, and neither agent nor the Catalogue answers at all\
**When** I invoke POST /v1/participants/{participantId}/offboardings for P\
**Then** the Offboarding service calls both agents and the Catalogue in parallel\
**And** I receive the answer within 60 seconds of my call\
**And** ACTIVE_CONTRACTS and ACTIVE_RESOURCE_DESCRIPTIONS show outcome NOT_POSSIBLE, result is STOPPED and P stays ACTIVE

**AC11** (main)
Traces to: OB-R03, OB-R08, AD-08, AD-09, I8, C5, decision 9
# GIVEN participant P is an ACTIVE provider that has held a credential\
**And** the Catalogue answers 409 with problem type urn:problem-type:simpl:catalogue:invalidState because the id of P cannot be translated to an issuer id\
**When** I invoke POST /v1/participants/{participantId}/offboardings for P\
**Then** the attempt shows ACTIVE_RESOURCE_DESCRIPTIONS with outcome NOT_POSSIBLE, never PASSED\
**And** result is STOPPED and P stays ACTIVE
