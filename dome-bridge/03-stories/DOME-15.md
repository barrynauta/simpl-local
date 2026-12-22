# DOME-15: [API] Governance Authority AI services publish an AI service as a DOME offering
- Status: Draft
- Type: Story
- Created: 2026-12-19
- Source: step 3 of the dome-bridge process

## Description and acceptance criteria

**As a** Governance Authority AI services,  
**I want** to publish a data space AI service marked for publication as a DOME offering,  
**so that** buyers outside the data space can find it in DOME.

Traces to: DOME-R18, DOME-R21, BP-DOME.11, AD-06, AD-07, I6, I8, publishOffering, getOffering

### How

POST /domeBridge/v1/offerings with the service account of the GA AI services (role dome-publisher, A4). Asynchronous: 202 and state PUBLISHING; the state is read with GET /domeBridge/v1/offerings/{aiServiceId}. One record per AI service. A repeated request for the same aiServiceId and aiServiceVersion returns the record while it is PUBLISHING, PUBLISHED, ALIGNING or WITHDRAWING; in FAILED or WITHDRAWN a request with the same or a new version starts a new attempt (202) (A12). A live offering is patched, not created again; after WITHDRAWN the Bridge creates a new DOME offering and the retired one stays retired (A13). While the record is PUBLISHING, PUBLISHED, ALIGNING or WITHDRAWING, another version answers 409 invalidState (use PUT when PUBLISHED). The work is a persisted item with a lease; before a create is retried the Bridge looks the offering up in DOME by the data space and aiServiceId, held in the TMF620 attribute the DOME initiative names (A16; the attribute name is open, O6). A retired offering does not count as found (A13). Retries from Q11: up to 3, with increasing delay, for technical errors only. A rejection by DOME is recorded with its reason and not retried (DOME-R18).

### Notes

- *Step 1, Q1:* the description is mapped with the DOME publication schema in the Bridge.
- *Step 1, Q2:* only the Governance Authority publishes.
- *Step 1, Q11 and V5:* failure handling is provisional; the architect confirms it in step 2.

Priority: P3

Independent test: with an onboarding in state CONNECTED and a DOME stub that accepts offerings, POST /domeBridge/v1/offerings for svc-1 version 1.0 answers 202 and GET then answers PUBLISHED.

Acceptance Criteria:

**AC1 (main)**  
Traces to: DOME-R18, AD-07, publishOffering, getOffering  
**Given** the onboarding has state CONNECTED  
**And** I call with the service account of the GA AI services  
**And** DOME accepts the offering  
**When** I send POST /domeBridge/v1/offerings with aiServiceId svc-1, aiServiceVersion 1.0 and a description that satisfies the DOME publication schema  
**Then** I receive 202 Accepted with state PUBLISHING  
**And** GET /domeBridge/v1/offerings/svc-1 later answers state PUBLISHED with a domeOfferingId and an href to DOME

**AC2 (main)**  
Traces to: DOME-R18, publishOffering  
**Given** the onboarding has state APPROVED  
**And** I call with the service account of the GA AI services  
**When** I send POST /domeBridge/v1/offerings with aiServiceId svc-1 and aiServiceVersion 1.0  
**Then** I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:notOnboarded  
**And** no call reaches DOME

**AC3 (main)**  
Traces to: DOME-R15, AD-06, publishOffering  
**Given** the onboarding has state CONNECTED  
**And** the DOME publication schema requires the field provider  
**When** I send POST /domeBridge/v1/offerings for svc-1 with a description without provider  
**Then** I receive 422 Unprocessable Entity with problem type urn:problem-type:simpl:domeBridge:mappingFailed whose invalidParams names provider  
**And** no call reaches DOME

**AC4 (main)**  
Traces to: DOME-R18, Q11, getOffering  
**Given** the onboarding has state CONNECTED  
**And** DOME is unavailable for every attempt to create the offering for svc-1  
**When** the Bridge has made its first attempt and 3 retries  
**Then** GET /domeBridge/v1/offerings/svc-1 answers state FAILED with a failureReason and attempts 4

**AC5 (corner)**  
Traces to: DOME-R18, publishOffering  
**Given** svc-1 version 1.0 was already requested  
**And** its record has state PUBLISHED  
**When** I send POST /domeBridge/v1/offerings with aiServiceId svc-1 and aiServiceVersion 1.0 and its description again  
**Then** I receive 200 OK with the existing record  
**And** DOME holds one offering for svc-1

**AC6 (corner)**  
Traces to: A4, publishOffering  
**Given** I am authenticated with the Federation Manager role only  
**When** I send POST /domeBridge/v1/offerings with aiServiceId svc-1 and aiServiceVersion 1.0  
**Then** I receive 403 Forbidden

**AC7 (corner)**  
Traces to: publishOffering  
**Given** I send no bearer token  
**When** I send POST /domeBridge/v1/offerings with aiServiceId svc-1 and aiServiceVersion 1.0  
**Then** I receive 401 Unauthorized

**AC8 (corner)**  
Traces to: DOME-R18, Q11, getOffering  
**Given** the onboarding has state CONNECTED  
**And** DOME rejects the offering for svc-1 with the reason category missing  
**When** the Bridge has made its first attempt  
**Then** GET /domeBridge/v1/offerings/svc-1 answers state FAILED with a failureReason that contains category missing and attempts 1

**AC9 (corner)**  
Traces to: DOME-R23, publishOffering  
**Given** the onboarding has state CONNECTED  
**And** I call with the service account of the GA AI services  
**And** DOME accepts the offering  
**When** I send POST /domeBridge/v1/offerings with aiServiceId svc-1, aiServiceVersion 1.0 and a description that satisfies the DOME publication schema  
**Then** I receive 202 Accepted  
**And** the structured log holds one audit entry with the service account, the time, the action publishOffering and the result accepted

**AC10 (corner)**  
Traces to: DOME-R18, publishOffering  
**Given** the onboarding has state CONNECTED  
**And** I call with the service account of the GA AI services  
**And** svc-1 version 1.0 has state FAILED with no domeOfferingId  
**When** I send POST /domeBridge/v1/offerings for svc-1 version 1.0 with a valid description  
**Then** I receive 202 Accepted with state PUBLISHING

**AC11 (corner)**  
Traces to: DOME-R18, A13, publishOffering  
**Given** the onboarding has state CONNECTED  
**And** I call with the service account of the GA AI services  
**And** svc-1 version 1.0 has state WITHDRAWN  
**When** I send POST /domeBridge/v1/offerings for svc-1 version 1.0 with a valid description  
**Then** I receive 202 Accepted with state PUBLISHING  
**And** the Bridge creates a new DOME offering  
**And** the retired DOME offering stays retired

**AC12 (corner)**  
Traces to: DOME-R18, DOME-R19, publishOffering  
**Given** the onboarding has state CONNECTED  
**And** I call with the service account of the GA AI services  
**And** svc-1 version 1.0 has state FAILED with a domeOfferingId  
**When** I send POST /domeBridge/v1/offerings for svc-1 version 1.0 with a valid description  
**Then** I receive 202 Accepted  
**And** the Bridge patches that DOME offering and creates no new one

**AC13 (corner)**  
Traces to: DOME-R19, publishOffering  
**Given** the onboarding has state CONNECTED  
**And** I call with the service account of the GA AI services  
**And** svc-1 has a record with version 1.0 in state PUBLISHED  
**When** I send POST /domeBridge/v1/offerings for svc-1 version 1.1 with a valid description  
**Then** I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:invalidState

**AC14 (corner)**  
Traces to: DOME-R15, publishOffering  
**Given** the onboarding has state CONNECTED  
**And** I call with the service account of the GA AI services  
**And** the DOME publication schema is not in memory  
**And** the Schema Manager cannot provide it  
**When** I send POST /domeBridge/v1/offerings for svc-1 version 1.0 with a valid description  
**Then** I receive 502 Bad Gateway with problem type urn:problem-type:simpl:domeBridge:schemaNotLoaded  
**And** no record is stored

**AC15 (corner)**  
Traces to: DOME-R24, AD-07, publishOffering  
**Given** the onboarding has state CONNECTED  
**And** I call with the service account of the GA AI services  
**And** svc-1 has state PUBLISHING  
**And** the replica that worked on it stopped  
**When** its lease expires  
**Then** another replica finishes the work  
**And** DOME holds one offering for svc-1

**AC16 (corner)**  
Traces to: DOME-R18, AD-07, publishOffering  
**Given** the onboarding has state CONNECTED  
**And** I call with the service account of the GA AI services  
**And** DOME created the offering for svc-1 but the answer timed out  
**When** the Bridge retries  
**Then** it first looks the offering up in DOME by the data space and aiServiceId in the external reference attribute  
**And** DOME holds one offering for svc-1

**AC17 (corner)**  
Traces to: DOME-R18, A12, publishOffering  
**Given** the onboarding has state CONNECTED  
**And** I call with the service account of the GA AI services  
**And** svc-1 version 1.0 has state FAILED with no domeOfferingId  
**When** I send POST /domeBridge/v1/offerings for svc-1 version 1.1 with a valid description  
**Then** I receive 202 Accepted with state PUBLISHING and aiServiceVersion 1.1

**AC18 (corner)**  
Traces to: DOME-R19, A12, publishOffering  
**Given** the onboarding has state CONNECTED  
**And** I call with the service account of the GA AI services  
**And** svc-1 version 1.0 has state FAILED with a domeOfferingId  
**When** I send POST /domeBridge/v1/offerings for svc-1 version 1.1 with a valid description  
**Then** I receive 202 Accepted with state PUBLISHING and aiServiceVersion 1.1  
**And** the Bridge patches that DOME offering and creates no new one

**AC19 (corner)**  
Traces to: DOME-R18, A12, A13, publishOffering  
**Given** the onboarding has state CONNECTED  
**And** I call with the service account of the GA AI services  
**And** svc-1 version 1.0 has state WITHDRAWN  
**When** I send POST /domeBridge/v1/offerings for svc-1 version 1.1 with a valid description  
**Then** I receive 202 Accepted with state PUBLISHING and aiServiceVersion 1.1  
**And** the Bridge creates a new DOME offering  
**And** the retired DOME offering stays retired

**AC20 (corner)**  
Traces to: A13, A16, AD-07, publishOffering  
**Given** the onboarding has state CONNECTED  
**And** I call with the service account of the GA AI services  
**And** svc-1 was published and then withdrawn  
**And** it is published again, DOME creates the new offering and the answer times out  
**When** the Bridge retries  
**Then** the look up by the external reference takes the new offering, not the retired one  
**And** DOME holds one offering for svc-1 that is not retired
