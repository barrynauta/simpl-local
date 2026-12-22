# DOME-17: [API] Governance Authority AI services withdraw a DOME offering
- Status: Draft
- Type: Story
- Created: 2026-12-19
- Source: step 3 of the dome-bridge process

## Description and acceptance criteria

**As a** Governance Authority AI services,  
**I want** to withdraw the DOME offering of an AI service,  
**so that** a decommissioned or no longer published AI service disappears from DOME.

Traces to: DOME-R18, DOME-R20, BP-DOME.12, AD-07, I6, I8, A20, withdrawOffering

### How

DELETE /domeBridge/v1/offerings/{aiServiceId}. Asynchronous: 202 and state WITHDRAWING; the DOME offering gets lifecycleStatus retired (A6); the record becomes WITHDRAWN, or FAILED with the reason when DOME rejects it or the retries are spent. A 404 from DOME on the retire is not a rejection: DOME no longer knows the offering, so the record becomes WITHDRAWN, with no retry (step 2, A20). A record with a domeOfferingId is live, also in FAILED: DELETE retires it in DOME. A record without one may still have been created when the answer of the last create timed out: DELETE looks it up in DOME before it records WITHDRAWN, and retires it when found (step 2, V22; DOME-R18). The lookup is part of the work item and follows the technical error rules of V21; while it runs the state is WITHDRAWING, and when it still fails the record is FAILED with the reason and is not recorded as WITHDRAWN (step 2, A17). Technical errors, rejections, retry delays and lease are as in DOME-15 (V21); 250 seconds is the sum of the delays plus one lease. Refused credentials, or a missing or unreadable secret, give FAILED with attempts 1 and no retry (V2). Offerings have no If-Match (ADR 0001).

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
**And** GET /domeBridge/v1/offerings/svc-1 later, within 250 seconds, answers state WITHDRAWN  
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
**And** DOME holds no offering for svc-1  
**When** I send DELETE /domeBridge/v1/offerings/svc-1  
**Then** I receive 202 Accepted with state WITHDRAWING  
**And** GET /domeBridge/v1/offerings/svc-1 later, within 250 seconds, answers state WITHDRAWN  
**And** the Bridge looks svc-1 up once in DOME and sends no withdrawal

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
**And** GET /domeBridge/v1/offerings/svc-1 later, within 250 seconds, answers state FAILED with a failureReason that contains not allowed and attempts 1  
**And** the record keeps its domeOfferingId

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

**AC10 (corner)**  
Traces to: DOME-R20, withdrawOffering, getOffering  
**Given** svc-1 has state PUBLISHED  
**And** DOME answers 503 to every attempt to withdraw the offering  
**When** I send DELETE /domeBridge/v1/offerings/svc-1  
**Then** GET /domeBridge/v1/offerings/svc-1 later, within 250 seconds, answers state FAILED with a failureReason and attempts 4  
**And** the record keeps its domeOfferingId

**AC11 (corner)**  
Traces to: DOME-R17, DOME-R20, withdrawOffering, getOffering  
**Given** svc-1 has state FAILED with no domeOfferingId  
**And** DOME holds a live offering for svc-1, created by an attempt whose answer timed out  
**And** DOME accepts the withdrawal  
**When** I send DELETE /domeBridge/v1/offerings/svc-1  
**Then** I receive 202 Accepted with state WITHDRAWING  
**And** GET /domeBridge/v1/offerings/svc-1 later, within 250 seconds, answers state WITHDRAWN  
**And** the DOME offering has lifecycleStatus retired

**AC12 (corner)**  
Traces to: DOME-R20, withdrawOffering, getOffering  
**Given** svc-1 has state PUBLISHED  
**And** DOME refuses the credentials of the data space  
**When** I send DELETE /domeBridge/v1/offerings/svc-1  
**Then** GET /domeBridge/v1/offerings/svc-1 later, within 250 seconds, answers state FAILED with a failureReason that names the credentials and attempts 1

**AC13 (corner)**  
Traces to: DOME-R20, withdrawOffering, getOffering  
**Given** svc-1 has state PUBLISHED  
**And** the DOME credential secret is missing or cannot be read  
**When** I send DELETE /domeBridge/v1/offerings/svc-1  
**Then** GET /domeBridge/v1/offerings/svc-1 later, within 250 seconds, answers state FAILED with a failureReason that names the credentials and attempts 1  
**And** no call reaches DOME

**AC14 (corner)**  
Traces to: DOME-R23, withdrawOffering  
**Given** I am authenticated with the Federation Manager role only  
**And** svc-1 has state PUBLISHED  
**When** I send DELETE /domeBridge/v1/offerings/svc-1  
**Then** I receive 403 Forbidden  
**And** svc-1 still has state PUBLISHED

**AC15 (corner)**  
Traces to: DOME-R17, DOME-R18, A17, withdrawOffering, getOffering  
**Given** svc-1 has state FAILED with no domeOfferingId  
**And** DOME answers 503 to every attempt to look the offering up  
**When** I send DELETE /domeBridge/v1/offerings/svc-1  
**Then** I receive 202 Accepted with state WITHDRAWING  
**And** GET /domeBridge/v1/offerings/svc-1 later, within 250 seconds, answers state FAILED with a failureReason and no domeOfferingId  
**And** the record is never WITHDRAWN and no withdrawal reaches DOME

**AC16 (corner)**  
Traces to: DOME-R20, A20, withdrawOffering, getOffering  
**Given** svc-1 has state PUBLISHED  
**And** DOME answers 404 to the withdrawal  
**When** I send DELETE /domeBridge/v1/offerings/svc-1  
**Then** I receive 202 Accepted with state WITHDRAWING  
**And** GET /domeBridge/v1/offerings/svc-1 later, within 250 seconds, answers state WITHDRAWN  
**And** DOME received 1 withdrawal
