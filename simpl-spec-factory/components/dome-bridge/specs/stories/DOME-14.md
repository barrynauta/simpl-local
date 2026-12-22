# DOME-14: [API] Federation Manager deactivates the onboarding of the data space
- Status: Draft
- Type: Story
- Created: 2026-12-19
- Source: step 3 of the dome-bridge process

## Description and acceptance criteria

**As a** Federation Manager,  
**I want** to take my data space out of the DOME Marketplace,  
**so that** no DOME offering remains for a data space that has left DOME.

Traces to: DOME-R14, DOME-R17, DOME-R20, DOME-R23, BP-DOME.10, AD-07, AD-08, I5, deactivateOnboarding

### How

POST /domeBridge/v1/onboarding/deactivation with If-Match. The answer is 202 with state DEACTIVATING; the result is read with GET /domeBridge/v1/onboarding. The Bridge first withdraws every live offering (one with a domeOfferingId that is not WITHDRAWN); if one withdrawal fails, the onboarding goes back to CONNECTED and deactivationFailure names the remaining offerings (Q3). A FAILED record without a domeOfferingId is looked up in DOME before it is recorded as WITHDRAWN (step 2, V22). The lookup follows the technical error rules of V21; when it still fails, the record stays FAILED, nothing is recorded as WITHDRAWN, and the onboarding goes back to CONNECTED with that offering among the remaining ones (step 2, A17). When the Bridge may not delete the secret, the onboarding holds secretRemovalRequired true (V27). Publish and align are refused while DEACTIVATING. After the withdrawals the Bridge deletes the secret in OpenBao and removes the reference (DOME-R14); if it may not delete, the Federation Manager removes the secret by hand (BP-DOME.10). An offering that is PUBLISHING, ALIGNING or WITHDRAWING when deactivation starts first ends that work; then the Bridge withdraws it if it is live (A14).

### Notes

- *Step 1, Q3:* withdraw all, then deactivate.

Priority: P2

Independent test: with an onboarding in state CONNECTED and no published offerings, POST /domeBridge/v1/onboarding/deactivation answers 202, and GET /domeBridge/v1/onboarding then answers state DEACTIVATED.

Acceptance Criteria:

**AC1 (main)**  
Traces to: DOME-R17, deactivateOnboarding  
**Given** I am authenticated with the Federation Manager role  
**And** the onboarding has state CONNECTED  
**And** no offering is live and none is in work  
**When** I send POST /domeBridge/v1/onboarding/deactivation with the current If-Match  
**Then** I receive 202 Accepted with state DEACTIVATING  
**And** GET /domeBridge/v1/onboarding later answers state DEACTIVATED

**AC2 (main)**  
Traces to: DOME-R17, DOME-R20, Q3, deactivateOnboarding  
**Given** I am authenticated with the Federation Manager role  
**And** the onboarding has state CONNECTED  
**And** the AI services svc-1 and svc-2 are published  
**And** DOME accepts every withdrawal  
**When** I send POST /domeBridge/v1/onboarding/deactivation with the current If-Match  
**Then** I receive 202 Accepted with state DEACTIVATING  
**And** GET /domeBridge/v1/onboarding later answers state DEACTIVATED  
**And** svc-1 and svc-2 have state WITHDRAWN

**AC3 (main)**  
Traces to: DOME-R17, Q3, deactivateOnboarding  
**Given** I am authenticated with the Federation Manager role  
**And** the onboarding has state CONNECTED  
**And** the AI services svc-1 and svc-2 are published  
**And** DOME refuses the withdrawal of svc-2  
**When** I send POST /domeBridge/v1/onboarding/deactivation with the current If-Match  
**Then** I receive 202 Accepted  
**And** GET /domeBridge/v1/onboarding later answers state CONNECTED with a deactivationFailure of type urn:problem-type:simpl:domeBridge:offeringsStillPublished whose remainingOfferings holds svc-2  
**And** svc-1 has state WITHDRAWN  
**And** svc-2 has state FAILED with its domeOfferingId  
**And** the DOME credential secret still exists in OpenBao

**AC4 (corner)**  
Traces to: deactivateOnboarding  
**Given** I am authenticated with the Federation Manager role  
**And** the onboarding has state DEACTIVATED  
**When** I send POST /domeBridge/v1/onboarding/deactivation with the current If-Match  
**Then** I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:invalidState

**AC5 (corner)**  
Traces to: DOME-R23, deactivateOnboarding  
**Given** I am authenticated without the Federation Manager role  
**And** the onboarding has state CONNECTED  
**When** I send POST /domeBridge/v1/onboarding/deactivation with the current If-Match  
**Then** I receive 403 Forbidden  
**And** the onboarding still has state CONNECTED

**AC6 (corner)**  
Traces to: DOME-R14, deactivateOnboarding  
**Given** I am authenticated with the Federation Manager role  
**And** the onboarding has state CONNECTED  
**And** no offering is live and none is in work  
**When** I send POST /domeBridge/v1/onboarding/deactivation with the current If-Match  
**Then** I receive 202 Accepted  
**And** GET /domeBridge/v1/onboarding later answers state DEACTIVATED  
**And** the DOME credential secret no longer exists in OpenBao  
**And** a publication request from the GA AI services answers 409 with problem type urn:problem-type:simpl:domeBridge:notOnboarded

**AC7 (corner)**  
Traces to: DOME-R17, deactivateOnboarding  
**Given** I am authenticated with the Federation Manager role  
**And** the onboarding has state DEACTIVATING  
**When** I send POST /domeBridge/v1/onboarding/deactivation with the current If-Match  
**Then** I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:invalidState

**AC8 (corner)**  
Traces to: DOME-R17, publishOffering  
**Given** the onboarding has state DEACTIVATING  
**And** I call with the service account of the GA AI services  
**When** I send POST /domeBridge/v1/offerings for svc-3 with a valid description  
**Then** I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:notOnboarded  
**And** no call reaches DOME

**AC9 (corner)**  
Traces to: DOME-R17, DOME-R20, deactivateOnboarding  
**Given** I am authenticated with the Federation Manager role  
**And** the onboarding has state CONNECTED  
**And** svc-1 has state FAILED with a domeOfferingId  
**And** DOME accepts every withdrawal  
**When** I send POST /domeBridge/v1/onboarding/deactivation with the current If-Match  
**Then** I receive 202 Accepted  
**And** svc-1 later has state WITHDRAWN  
**And** its DOME offering has lifecycleStatus retired

**AC10 (corner)**  
Traces to: DOME-R14, AD-08, deactivateOnboarding  
**Given** I am authenticated with the Federation Manager role  
**And** the onboarding has state CONNECTED  
**And** no offering is live and none is in work  
**And** the Bridge is not allowed to delete the secret  
**When** I send POST /domeBridge/v1/onboarding/deactivation with the current If-Match  
**Then** I receive 202 Accepted  
**And** the onboarding later has state DEACTIVATED  
**And** the technical log says that the secret must be removed by hand  
**And** GET /domeBridge/v1/onboarding answers secretRemovalRequired true

**AC11 (corner)**  
Traces to: deactivateOnboarding  
**Given** I am authenticated with the Federation Manager role  
**And** the data space has no onboarding  
**When** I send POST /domeBridge/v1/onboarding/deactivation with If-Match "1"  
**Then** I receive 404 Not Found

**AC12 (corner)**  
Traces to: DOME-R17, A14, deactivateOnboarding  
**Given** I am authenticated with the Federation Manager role  
**And** the onboarding has state CONNECTED  
**And** svc-1 has state PUBLISHING  
**And** DOME accepts the offering and later its withdrawal  
**When** I send POST /domeBridge/v1/onboarding/deactivation with the current If-Match  
**Then** I receive 202 Accepted with state DEACTIVATING  
**And** the Bridge sends no withdrawal for svc-1 before the publication has ended  
**And** svc-1 later has state WITHDRAWN  
**And** its DOME offering has lifecycleStatus retired  
**And** the onboarding later has state DEACTIVATED

**AC13 (corner)**  
Traces to: DOME-R17, A14, deactivateOnboarding  
**Given** I am authenticated with the Federation Manager role  
**And** the onboarding has state CONNECTED  
**And** svc-1 has state ALIGNING  
**And** DOME accepts the change and later the withdrawal  
**When** I send POST /domeBridge/v1/onboarding/deactivation with the current If-Match  
**Then** I receive 202 Accepted with state DEACTIVATING  
**And** the Bridge sends no withdrawal for svc-1 before the alignment has ended  
**And** svc-1 later has state WITHDRAWN  
**And** the onboarding later has state DEACTIVATED

**AC14 (corner)**  
Traces to: DOME-R17, A14, deactivateOnboarding  
**Given** I am authenticated with the Federation Manager role  
**And** the onboarding has state CONNECTED  
**And** svc-1 has state WITHDRAWING  
**And** DOME accepts the withdrawal  
**When** I send POST /domeBridge/v1/onboarding/deactivation with the current If-Match  
**Then** I receive 202 Accepted with state DEACTIVATING  
**And** svc-1 later has state WITHDRAWN  
**And** DOME receives one withdrawal for svc-1  
**And** the onboarding later has state DEACTIVATED

**AC15 (corner)**  
Traces to: DOME-R17, A14, deactivateOnboarding  
**Given** I am authenticated with the Federation Manager role  
**And** the onboarding has state CONNECTED  
**And** svc-1 has state PUBLISHING  
**And** DOME rejects the offering  
**When** I send POST /domeBridge/v1/onboarding/deactivation with the current If-Match  
**Then** I receive 202 Accepted with state DEACTIVATING  
**And** svc-1 later has state WITHDRAWN with no domeOfferingId  
**And** no withdrawal for svc-1 reaches DOME  
**And** the onboarding later has state DEACTIVATED

**AC16 (corner)**  
Traces to: DOME-R17, deactivateOnboarding  
**Given** I am authenticated with the Federation Manager role  
**And** the onboarding has state CONNECTED with a deactivationFailure that names svc-2  
**And** svc-2 has state FAILED with a domeOfferingId  
**And** DOME now accepts the withdrawal  
**When** I send POST /domeBridge/v1/onboarding/deactivation with the current If-Match  
**Then** I receive 202 Accepted with state DEACTIVATING  
**And** GET /domeBridge/v1/onboarding later answers state DEACTIVATED  
**And** svc-2 has state WITHDRAWN

**AC17 (corner)**  
Traces to: deactivateOnboarding  
**Given** I am authenticated with the Federation Manager role  
**And** the onboarding has state CONNECTED and version 3  
**When** I send POST /domeBridge/v1/onboarding/deactivation with If-Match "2"  
**Then** I receive 412 Precondition Failed with problem type urn:problem-type:simpl:domeBridge:versionMismatch  
**And** the onboarding still has state CONNECTED

**AC18 (corner)**  
Traces to: deactivateOnboarding  
**Given** I am authenticated with the Federation Manager role  
**And** the onboarding has state CONNECTED  
**When** I send POST /domeBridge/v1/onboarding/deactivation without If-Match  
**Then** I receive 428 Precondition Required with problem type urn:problem-type:simpl:domeBridge:versionRequired  
**And** the onboarding still has state CONNECTED

**AC19 (corner)**  
Traces to: DOME-R17, A17, deactivateOnboarding, getOffering  
**Given** I am authenticated with the Federation Manager role  
**And** the onboarding has state CONNECTED  
**And** svc-2 has state FAILED with no domeOfferingId  
**And** DOME answers 503 to every attempt to look the offering up  
**When** I send POST /domeBridge/v1/onboarding/deactivation with the current If-Match  
**Then** I receive 202 Accepted with state DEACTIVATING  
**And** GET /domeBridge/v1/onboarding later, within 250 seconds, answers state CONNECTED with a deactivationFailure of type urn:problem-type:simpl:domeBridge:offeringsStillPublished whose remainingOfferings holds svc-2  
**And** svc-2 has state FAILED with a failureReason  
**And** the DOME credential secret still exists in OpenBao
