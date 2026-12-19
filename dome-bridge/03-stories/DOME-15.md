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

POST /v1/offerings with the service account of the GA AI services (role dome-publisher, A4). Asynchronous: 202 and state PUBLISHING; the state is read with GET /v1/offerings/{aiServiceId}. Idempotent on aiServiceId and aiServiceVersion. Retries from Q11: up to 3, with increasing delay.

### Notes

- *Step 1, Q1:* the description is mapped with the DOME publication schema in the Bridge.
- *Step 1, Q2:* only the Governance Authority publishes.
- *Step 1, Q11:* failure handling is a proposal.

Priority: P3

Independent test: with an onboarding in state CONNECTED and a DOME stub that accepts offerings, POST /v1/offerings for svc-1 version 1.0 answers 202 and GET then answers PUBLISHED.

Acceptance Criteria:

**AC1 (main)**  
Traces to: DOME-R18, AD-07, publishOffering, getOffering  
**Given** the onboarding has state CONNECTED  
**And** I call with the service account of the GA AI services  
**And** DOME accepts the offering  
**When** I send POST /v1/offerings with aiServiceId svc-1, aiServiceVersion 1.0 and a description that satisfies the DOME publication schema  
**Then** I receive 202 Accepted with state PUBLISHING  
**And** GET /v1/offerings/svc-1 later answers state PUBLISHED with a domeOfferingId and an href to DOME

**AC2 (main)**  
Traces to: DOME-R18, publishOffering  
**Given** the onboarding has state APPROVED  
**And** I call with the service account of the GA AI services  
**When** I send POST /v1/offerings with aiServiceId svc-1 and aiServiceVersion 1.0  
**Then** I receive 409 Conflict with problem type urn:problem-type:dome-bridge:notOnboarded  
**And** no call reaches DOME

**AC3 (main)**  
Traces to: DOME-R15, AD-06, publishOffering  
**Given** the onboarding has state CONNECTED  
**And** the DOME publication schema requires the field provider  
**When** I send POST /v1/offerings for svc-1 with a description without provider  
**Then** I receive 422 Unprocessable Entity with problem type urn:problem-type:dome-bridge:mappingFailed whose invalidParams names provider  
**And** no call reaches DOME

**AC4 (main)**  
Traces to: DOME-R18, Q11, getOffering  
**Given** the onboarding has state CONNECTED  
**And** DOME refuses every attempt to create the offering for svc-1  
**When** the Bridge has made its first attempt and 3 retries  
**Then** GET /v1/offerings/svc-1 answers state FAILED with a failureReason and attempts 4

**AC5 (corner)**  
Traces to: DOME-R18, publishOffering  
**Given** svc-1 version 1.0 was already requested  
**When** I send POST /v1/offerings with aiServiceId svc-1 and aiServiceVersion 1.0 again  
**Then** I receive 200 OK with the existing record  
**And** DOME holds one offering for svc-1

**AC6 (corner)**  
Traces to: A4, publishOffering  
**Given** I am authenticated with the Federation Manager role only  
**When** I send POST /v1/offerings with aiServiceId svc-1 and aiServiceVersion 1.0  
**Then** I receive 403 Forbidden

**AC7 (corner)**  
Traces to: publishOffering  
**Given** I send no bearer token  
**When** I send POST /v1/offerings with aiServiceId svc-1 and aiServiceVersion 1.0  
**Then** I receive 401 Unauthorized
