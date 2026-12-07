# OFFB-7: [API] A check that cannot be performed stops the off-boarding
- Status: Draft
- Type: Story
- Created: 2026-12-04
- Source: step 3 of the simpl-offboarding experiment (03-user-stories)

## Description and acceptance criteria

**As** the Offboarding service,  
**I want** to count a check that cannot be done as NOT_POSSIBLE, after a few short retries,  
**so that** the off-boarding fails closed: a participant whose contracts or publications could not be verified is never revoked.

Traces to: OB-R08, BP-OB.02, BP-OB.03, BP-OB.04, AD-09, AD-25, I8, I10, offboardParticipant

### How

Treat a check as NOT_POSSIBLE when its call gets any answer other than 200 with a body that matches the schema (a timeout, a 4xx or 5xx answer, a malformed body, a TLS failure, an open circuit breaker), when an agent of the participant cannot be reached, or when an agent's host name, address or server certificate fails the checks of AD-25, after a bounded retry for transient errors within the time limits (A22, refined by M6: 10 seconds per call, two retries after waits of 1 and 2 seconds, a circuit breaker per agent, checks ended after 30 seconds, at most 60 seconds for the whole off-boarding)

### Notes

- *Step 4, C5, C6, C7:* any answer other than 200 with a valid body makes the check NOT_POSSIBLE, a 4xx answer and a malformed body included. Only a timeout, a connection failure and the answers 502, 503 and 504 are retried. All agents and the Catalogue are called in parallel; a check still without an answer when the 60 seconds are reached is NOT_POSSIBLE and the attempt ends STOPPED.
- *Validation, decision 9:* the Catalogue's 409 for a participant id it cannot translate to an issuer id is one more answer that makes the resource description check NOT_POSSIBLE.
- *Validation round 2, M6, M16, m12:* the story text above was reworded to say what C5, C6, C7 and M6 decided (V3 proposed). The tier2Fqdn values come from participants' CSRs, so the host name is checked against the allowed suffixes, the resolved address must not be loopback, link-local, private or the governance authority's own, and the answering agent's server certificate must be one of the participant's own credentials; a failure is NOT_POSSIBLE and is not retried (AD-25, V4 proposed, OWASP-11). The Catalogue gets the same time limit and retries as an agent call (A22, M6).
- *Factory run 1, A34, O8, 5 Dec 2026:* each agent host has its own certificate and credentialId; agents and the circuit breaker are keyed by tier2Fqdn, and the credentialId is only the binding check of AD-25. AC4, AC12 and AC14 are not verifiable black box (a test stack offers no host outside .example and no endpoint behind a private address); the service's own tests cover them. The credentialId function is assumed until the Identity Provider owners answer (O8): the published limit of 64 characters stays.

## Acceptance criteria

**AC1 (main)**  
Traces to: OB-R08, BP-OB.02, BP-OB.04, AD-09, A22, I10  
**Given** participant P is ACTIVE with one agent whose Contract Manager does not answer within 10 seconds, on the first call nor on the two retries  
**When** I invoke POST /v1/participants/{participantId}/offboardings for P  
**Then** the attempt shows ACTIVE_CONTRACTS with outcome NOT_POSSIBLE  
**And** result is STOPPED and P stays ACTIVE

**AC2 (main)**  
Traces to: OB-R08, BP-OB.03, BP-OB.04, AD-09, I8  
**Given** participant P is an ACTIVE provider and the Catalogue answers 503 on the first call and on both retries  
**When** I invoke POST /v1/participants/{participantId}/offboardings for P  
**Then** the attempt shows ACTIVE_RESOURCE_DESCRIPTIONS with outcome NOT_POSSIBLE  
**And** result is STOPPED and P stays ACTIVE

**AC3 (main)**  
Traces to: OB-R08, AD-09, AD-19, A2, C3  
**Given** participant P is ACTIVE with two agents  
**And** the Contract Manager of agent-a.example reports 1 agreement and 0 negotiations  
**And** agent-b.example cannot be reached (connection refused or host name not resolved)  
**When** I invoke POST /v1/participants/{participantId}/offboardings for P  
**Then** the attempt shows ACTIVE_CONTRACTS with outcome NOT_POSSIBLE and no activeCount, because the count would be incomplete  
**And** result is STOPPED

**AC4 (corner)**  
Traces to: OB-R08, AD-09  
**Given** the TLS handshake with an agent of participant P fails (for example its server certificate is not trusted)  
**When** I invoke POST /v1/participants/{participantId}/offboardings for P  
**Then** the attempt shows ACTIVE_CONTRACTS with outcome NOT_POSSIBLE

**AC5 (corner)**  
Traces to: OB-R08, AD-09, ARCH-34, C28  
**Given** the circuit breaker for an agent of participant P is open  
**When** I invoke POST /v1/participants/{participantId}/offboardings for P  
**Then** the Offboarding service makes no call to that agent  
**And** the attempt shows ACTIVE_CONTRACTS with outcome NOT_POSSIBLE

**AC6 (corner)**  
Traces to: OB-R08, AD-09, getActiveContractSummary, C7  
**Given** the Contract Manager of an agent of participant P answers 500 internalError (not retried), or 504 dependencyTimeout on every try  
**When** I invoke POST /v1/participants/{participantId}/offboardings for P  
**Then** the attempt shows ACTIVE_CONTRACTS with outcome NOT_POSSIBLE

**AC7 (corner)**  
Traces to: OB-R08, AD-09, C5  
**Given** the Contract Manager of an agent of participant P answers 401 or 403, or answers 200 with a body that does not match ActiveContractSummary (for example a missing negotiations member or a negative count)  
**When** I invoke POST /v1/participants/{participantId}/offboardings for P  
**Then** the attempt shows ACTIVE_CONTRACTS with outcome NOT_POSSIBLE, because the check could not be performed

**AC8 (corner)**  
Traces to: A22, ARCH-33  
**Given** the Contract Manager of the only agent of participant P times out on the first call and answers 0 agreements and 0 negotiations on the first retry  
**When** I invoke POST /v1/participants/{participantId}/offboardings for P  
**Then** the attempt shows ACTIVE_CONTRACTS with outcome PASSED

**AC9 (corner)**  
Traces to: A22, ARCH-33, C7, M6  
**Given** the Contract Manager of an agent of participant P keeps timing out, or keeps answering 502, 503 or 504  
**When** I invoke POST /v1/participants/{participantId}/offboardings for P  
**Then** the Offboarding service calls that agent at most three times in this attempt (one call and two retries), waiting 1 second before the first retry and 2 seconds before the second  
**And** when the agent instead answers 500, 401, 403 or another 4xx, or the TLS handshake fails, it is called once and not retried

**AC10 (main)**  
Traces to: OB-R08, A22, AD-09, C6, M6, m30, V3  
**Given** participant P is an ACTIVE provider with two agents, and neither agent nor the Catalogue answers at all, so each call times out after 10 seconds and is retried after 1 and 2 seconds (33 seconds per target)  
**When** I invoke POST /v1/participants/{participantId}/offboardings for P  
**Then** 30 seconds after my call the checks end without waiting for the last retries  
**And** each of the two agents and the Catalogue received its first call within 2 seconds of my call, so they are called in parallel  
**And** I receive the answer within 60 seconds of my call  
**And** ACTIVE_CONTRACTS and ACTIVE_RESOURCE_DESCRIPTIONS show outcome NOT_POSSIBLE, result is STOPPED and P stays ACTIVE

**AC11 (main)**  
Traces to: OB-R03, OB-R08, AD-08, AD-09, I8, C5, decision 9  
**Given** participant P is an ACTIVE provider that has held a credential  
**And** the Catalogue answers 409 with problem type urn:problem-type:simpl:catalogue:invalidState because the id of P cannot be translated to an issuer id  
**When** I invoke POST /v1/participants/{participantId}/offboardings for P  
**Then** the attempt shows ACTIVE_RESOURCE_DESCRIPTIONS with outcome NOT_POSSIBLE, never PASSED  
**And** result is STOPPED and P stays ACTIVE

**AC12 (main)**  
Traces to: OB-R02, OB-R08, AD-09, AD-25, I10, OWASP-11, M16, V4  
**Given** participant P is ACTIVE with agent agent-a.example, whose host name resolves to a loopback, link-local or private address, or to an address of the governance authority agent  
**When** I invoke POST /v1/participants/{participantId}/offboardings for P  
**Then** the Offboarding service makes no call to that address and does not retry  
**And** the attempt shows ACTIVE_CONTRACTS with outcome NOT_POSSIBLE and result STOPPED

**AC13 (main)**  
Traces to: OB-R02, OB-R08, AD-25, I10, M16, V4  
**Given** participant P is ACTIVE with agent agent-a.example  
**And** the agent that answers at agent-a.example presents a server certificate that is not one of the credentials of P (for example a valid certificate of participant Q)  
**When** I invoke POST /v1/participants/{participantId}/offboardings for P  
**Then** its answer is not used: the attempt shows ACTIVE_CONTRACTS with outcome NOT_POSSIBLE, never PASSED, and result STOPPED

**AC14 (corner)**  
Traces to: OB-R08, AD-25, M16, V4  
**Given** participant P is ACTIVE with an agent whose tier2Fqdn is no longer under an allowed suffix of the data space (the list was changed after the CSR)  
**When** I invoke POST /v1/participants/{participantId}/offboardings for P  
**Then** that agent is not called and the attempt shows ACTIVE_CONTRACTS with outcome NOT_POSSIBLE
