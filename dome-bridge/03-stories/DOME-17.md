# DOME-17: [API] Governance Authority AI services withdraw a DOME offering
- Status: Draft
- Type: Story
- Created: 2026-12-19
- Source: step 3 of the dome-bridge process

## Description and acceptance criteria

**As a** Governance Authority AI services,  
**I want** to withdraw the DOME offering of an AI service,  
**so that** a decommissioned or no longer published AI service disappears from DOME.

Traces to: DOME-R18, DOME-R20, BP-DOME.12, AD-07, I6, I8, withdrawOffering

### How

DELETE /domeBridge/v1/offerings/{aiServiceId}. Asynchronous: 202 and state WITHDRAWING; the DOME offering gets lifecycleStatus retired (A6); the record becomes WITHDRAWN, or FAILED with the reason when DOME rejects it or the retries are spent. A record with a domeOfferingId is live, also in FAILED: DELETE retires it in DOME. A record without one was never created: DELETE only records it as WITHDRAWN, without a call to DOME (DOME-R18). Offerings have no If-Match (ADR 0001).

### Notes

- *Step 2, A6:* retire, do not delete, in DOME.

Priority: P3

Independent test: with svc-1 PUBLISHED, DELETE /domeBridge/v1/offerings/svc-1 answers 202 and GET then answers WITHDRAWN.

Acceptance Criteria:

**AC1 (main)**  
Traces to: DOME-R20, A6, withdrawOffering  
**Given** svc-1 has state PUBLISHED  
**And** DOME accepts the change  
**When** I send DELETE /domeBridge/v1/offerings/svc-1  
**Then** I receive 202 Accepted with state WITHDRAWING  
**And** GET /domeBridge/v1/offerings/svc-1 later answers state WITHDRAWN  
**And** the DOME offering has lifecycleStatus retired

**AC2 (main)**  
Traces to: withdrawOffering  
**Given** no offering exists for svc-9  
**When** I send DELETE /domeBridge/v1/offerings/svc-9  
**Then** I receive 404 Not Found

**AC3 (corner)**  
Traces to: DOME-R20, withdrawOffering  
**Given** svc-1 has state WITHDRAWN  
**When** I send DELETE /domeBridge/v1/offerings/svc-1  
**Then** I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:invalidState

**AC4 (corner)**  
Traces to: DOME-R20, withdrawOffering  
**Given** svc-1 has state PUBLISHING  
**When** I send DELETE /domeBridge/v1/offerings/svc-1  
**Then** I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:invalidState

**AC5 (corner)**  
Traces to: DOME-R18, withdrawOffering  
**Given** svc-1 has state FAILED with no domeOfferingId  
**When** I send DELETE /domeBridge/v1/offerings/svc-1  
**Then** I receive 202 Accepted  
**And** GET /domeBridge/v1/offerings/svc-1 later answers state WITHDRAWN  
**And** no call reaches DOME

**AC6 (corner)**  
Traces to: DOME-R20, withdrawOffering  
**Given** svc-1 has state FAILED with a domeOfferingId  
**And** DOME accepts the change  
**When** I send DELETE /domeBridge/v1/offerings/svc-1  
**Then** I receive 202 Accepted with state WITHDRAWING  
**And** the DOME offering has lifecycleStatus retired

**AC7 (corner)**  
Traces to: DOME-R18, DOME-R20, withdrawOffering  
**Given** svc-1 has state PUBLISHED  
**And** DOME rejects the withdrawal with the reason not allowed  
**When** I send DELETE /domeBridge/v1/offerings/svc-1  
**Then** I receive 202 Accepted  
**And** GET /domeBridge/v1/offerings/svc-1 later answers state FAILED with a failureReason that contains not allowed

**AC8 (corner)**  
Traces to: DOME-R20, withdrawOffering  
**Given** svc-1 has state ALIGNING  
**When** I send DELETE /domeBridge/v1/offerings/svc-1  
**Then** I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:invalidState

**AC9 (corner)**  
Traces to: DOME-R24, AD-07, withdrawOffering  
**Given** svc-1 has state WITHDRAWING  
**And** the replica that worked on it stopped  
**When** its lease expires  
**Then** another replica finishes the withdrawal
