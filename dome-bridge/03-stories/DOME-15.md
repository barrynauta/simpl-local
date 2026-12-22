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

POST /domeBridge/v1/offerings with the service account of the GA AI services (role dome-publisher, A4). Asynchronous: 202 and state PUBLISHING; the state is read with GET /domeBridge/v1/offerings/{aiServiceId}. One record per AI service. A repeated request for the same aiServiceId and aiServiceVersion returns the record while it is PUBLISHING, PUBLISHED, ALIGNING or WITHDRAWING; in FAILED or WITHDRAWN a request with the same or a new version starts a new attempt (202) (A12). A live offering is patched, not created again; after WITHDRAWN the Bridge creates a new DOME offering and the retired one stays retired (A13). While the record is PUBLISHING, PUBLISHED, ALIGNING or WITHDRAWING, another version answers 409 invalidState (use PUT when PUBLISHED). The work is a persisted item with a lease; before a create is retried the Bridge looks the offering up in DOME by the data space and aiServiceId, held in the TMF620 attribute the DOME initiative names (A16; the attribute name is open, O6). A retired offering does not count as found (A13). Retries from Q11: up to 3, with increasing delay, for technical errors only. A rejection by DOME is recorded with its reason and not retried (DOME-R18). Technical errors are: no answer within 5 seconds, a connection error, 408, 429 and 5xx; every other 4xx, 401 and 403 included, is a rejection. The delays are 10, 30 and 90 seconds and the lease is 2 minutes, both deployment values (step 2, V21). The bound of 250 seconds in the criteria is the sum of the delays plus one lease, with these values. When the last create attempt times out, the Bridge looks the offering up before it records FAILED, and keeps its id when found (V22). That lookup is part of the work item and follows the same technical error rules; when it still fails, the record is FAILED with the reason (step 2, A17). The bound is then 380 seconds: the delays of the create, the delays of the lookup and one lease. Refused credentials, or a missing or unreadable secret, give FAILED with attempts 1 and no retry; with a missing or unreadable secret DOME is not called (V2).

### Notes

- *Step 1, Q1:* the description is mapped with the DOME publication schema in the Bridge.
- *Step 1, Q2:* only the Governance Authority publishes.
- *Step 1, Q11 and V5:* the failure handling is confirmed by the step 2 approval (step 2, V31).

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
**And** GET /domeBridge/v1/offerings/svc-1 later, within 250 seconds, answers state PUBLISHED with a domeOfferingId and an href to DOME

**AC2 (main)**  
Traces to: DOME-R18, publishOffering  
**Given** the onboarding has state APPROVED  
**And** I call with the service account of the GA AI services  
**When** I send POST /domeBridge/v1/offerings with aiServiceId svc-1 and aiServiceVersion 1.0 and a valid description  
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
**And** DOME answers 503 to every attempt to create the offering for svc-1  
**When** the Bridge has made its first attempt and 3 retries  
**Then** GET /domeBridge/v1/offerings/svc-1 later, within 250 seconds, answers state FAILED with a failureReason and attempts 4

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

**AC8 (main)**  
Traces to: DOME-R18, Q11, getOffering  
**Given** the onboarding has state CONNECTED  
**And** DOME answers 400 to the create for svc-1 with the reason category missing  
**When** the Bridge has made its first attempt  
**Then** GET /domeBridge/v1/offerings/svc-1 later, within 250 seconds, answers state FAILED with a failureReason that contains category missing and attempts 1

**AC9 (corner)**  
Traces to: DOME-R23, publishOffering  
**Given** the onboarding has state CONNECTED  
**And** I call with the service account of the GA AI services  
**And** DOME accepts the offering  
**When** I send POST /domeBridge/v1/offerings with aiServiceId svc-1, aiServiceVersion 1.0 and a description that satisfies the DOME publication schema  
**Then** I receive 202 Accepted  
**And** the structured log holds one audit entry for the request with the service account, the time, the action publishOffering and the result accepted  
**And** after the publication ends a second entry with the result success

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

**AC21 (corner)**  
Traces to: DOME-R18, publishOffering  
**Given** the onboarding has state CONNECTED  
**And** I call with the service account of the GA AI services  
**And** svc-1 version 1.0 has state PUBLISHING  
**When** I send POST /domeBridge/v1/offerings for svc-1 version 1.0 with its description again  
**Then** I receive 200 OK with the existing record  
**And** there is one record and DOME holds one offering for svc-1

**AC22 (corner)**  
Traces to: DOME-R18, publishOffering  
**Given** the onboarding has state CONNECTED  
**And** I call with the service account of the GA AI services  
**And** no record exists for svc-1  
**When** two identical POST /domeBridge/v1/offerings requests for svc-1 version 1.0 with a valid description arrive at the same moment  
**Then** one answer is 202 Accepted and the other is 200 OK with the same record  
**And** there is one record and DOME holds one offering for svc-1

**AC23 (corner)**  
Traces to: DOME-R19, publishOffering  
**Given** the onboarding has state CONNECTED  
**And** I call with the service account of the GA AI services  
**And** svc-1 version 1.0 has state PUBLISHING  
**When** I send POST /domeBridge/v1/offerings for svc-1 version 1.1 with a valid description  
**Then** I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:invalidState

**AC24 (corner)**  
Traces to: DOME-R18, publishOffering, getOffering  
**Given** the onboarding has state CONNECTED  
**And** I call with the service account of the GA AI services  
**And** DOME answers 429 to the first attempt to create the offering for svc-1 and accepts the first retry  
**When** I send POST /domeBridge/v1/offerings for svc-1 version 1.0 with a valid description  
**Then** GET /domeBridge/v1/offerings/svc-1 later, within 250 seconds, answers state PUBLISHED with attempts 2

**AC25 (corner)**  
Traces to: DOME-R18, publishOffering, getOffering  
**Given** the onboarding has state CONNECTED  
**And** I call with the service account of the GA AI services  
**And** DOME answers 422 to the create for svc-1 with a reason  
**When** I send POST /domeBridge/v1/offerings for svc-1 version 1.0 with a valid description  
**Then** GET /domeBridge/v1/offerings/svc-1 later, within 250 seconds, answers state FAILED with that failureReason and attempts 1  
**And** the create is not retried

**AC26 (corner)**  
Traces to: DOME-R17, DOME-R18, AD-07, publishOffering, getOffering  
**Given** the onboarding has state CONNECTED  
**And** I call with the service account of the GA AI services  
**And** DOME creates the offering for svc-1 on the last attempt and the answer times out, after 3 failed attempts  
**When** I send POST /domeBridge/v1/offerings for svc-1 version 1.0 with a valid description  
**Then** the Bridge looks the offering up in DOME before it records the result  
**And** GET /domeBridge/v1/offerings/svc-1 later, within 250 seconds, answers state FAILED with a domeOfferingId

**AC27 (corner)**  
Traces to: DOME-R18, publishOffering, getOffering  
**Given** the onboarding has state CONNECTED  
**And** I call with the service account of the GA AI services  
**And** DOME refuses the credentials of the data space  
**When** I send POST /domeBridge/v1/offerings for svc-1 version 1.0 with a valid description  
**Then** GET /domeBridge/v1/offerings/svc-1 later, within 250 seconds, answers state FAILED with a failureReason that names the credentials and attempts 1  
**And** the create is not retried

**AC28 (corner)**  
Traces to: DOME-R18, publishOffering, getOffering  
**Given** the onboarding has state CONNECTED  
**And** I call with the service account of the GA AI services  
**And** the DOME credential secret is missing or cannot be read  
**When** I send POST /domeBridge/v1/offerings for svc-1 version 1.0 with a valid description  
**Then** GET /domeBridge/v1/offerings/svc-1 later, within 250 seconds, answers state FAILED with a failureReason that names the credentials and attempts 1  
**And** no call reaches DOME

**AC29 (corner)**  
Traces to: DOME-R17, publishOffering  
**Given** the data space was deactivated  
**And** I call with the service account of the GA AI services  
**And** svc-1 has state WITHDRAWN  
**When** I send POST /domeBridge/v1/offerings for svc-1 version 1.0 with a valid description  
**Then** I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:notOnboarded  
**And** no call reaches DOME

**AC30 (corner)**  
Traces to: publishOffering  
**Given** the onboarding has state CONNECTED  
**And** I call with the service account of the GA AI services  
**When** I send POST /domeBridge/v1/offerings with aiServiceVersion 1.0 and a description and no aiServiceId  
**Then** I receive 400 Bad Request with a problem body whose invalidParams names aiServiceId

**AC31 (corner)**  
Traces to: publishOffering  
**Given** the onboarding has state CONNECTED  
**And** I call with the service account of the GA AI services  
**When** I send POST /domeBridge/v1/offerings with an aiServiceId of 201 characters, aiServiceVersion 1.0 and a description  
**Then** I receive 400 Bad Request with a problem body whose invalidParams names aiServiceId

**AC32 (corner)**  
Traces to: getOffering  
**Given** the onboarding has state CONNECTED  
**And** I call with the service account of the GA AI services  
**And** no offering exists for svc-9  
**When** I send GET /domeBridge/v1/offerings/svc-9  
**Then** I receive 404 Not Found

**AC33 (corner)**  
Traces to: DOME-R17, DOME-R18, A17, publishOffering, getOffering  
**Given** the onboarding has state CONNECTED  
**And** I call with the service account of the GA AI services  
**And** every attempt to create the offering for svc-1 times out  
**And** the lookup before each retried create answers that DOME holds no offering  
**And** DOME answers 503 to the lookup after the last create attempt and to every retry of that lookup  
**When** I send POST /domeBridge/v1/offerings for svc-1 version 1.0 with a valid description  
**Then** GET /domeBridge/v1/offerings/svc-1 later, within 380 seconds, answers state FAILED with a failureReason and no domeOfferingId
