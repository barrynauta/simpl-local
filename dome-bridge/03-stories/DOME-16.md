# DOME-16: [API] Governance Authority AI services align a DOME offering with a new version
- Status: Draft
- Type: Story
- Created: 2026-12-19
- Source: step 3 of the dome-bridge process

## Description and acceptance criteria

**As a** Governance Authority AI services,  
**I want** a change or a new version of a published AI service to reach its DOME offering,  
**so that** DOME never shows an outdated description.

Traces to: DOME-R19, BP-DOME.12, AD-07, I6, I8, alignOffering

### How

PUT /domeBridge/v1/offerings/{aiServiceId} with the new version and description. Asynchronous: 202 and state ALIGNING. Simpl-Open is the authoritative source. The existing DOME offering is updated in place, so DOME is never without an offering for the AI service (DOME-R19). The body holds aiServiceVersion and description, not aiServiceId. Offerings have no If-Match (ADR 0001): a change during PUBLISHING or ALIGNING answers 409 and the AI services retry.

Priority: P3

Independent test: with svc-1 PUBLISHED at version 1.0, PUT /domeBridge/v1/offerings/svc-1 with version 1.1 answers 202 and GET then answers PUBLISHED with version 1.1.

Acceptance Criteria:

**AC1 (main)**  
Traces to: DOME-R19, alignOffering  
**Given** svc-1 has state PUBLISHED with aiServiceVersion 1.0  
**And** DOME accepts the change  
**When** I send PUT /domeBridge/v1/offerings/svc-1 with aiServiceVersion 1.1 and its description  
**Then** I receive 202 Accepted with state ALIGNING  
**And** GET /domeBridge/v1/offerings/svc-1 later answers state PUBLISHED with aiServiceVersion 1.1  
**And** the DOME offering carries the description of version 1.1  
**And** DOME held an offering for svc-1 at every moment of the change

**AC2 (main)**  
Traces to: alignOffering  
**Given** no offering exists for svc-9  
**When** I send PUT /domeBridge/v1/offerings/svc-9 with aiServiceVersion 1.1  
**Then** I receive 404 Not Found

**AC3 (main)**  
Traces to: DOME-R19, alignOffering  
**Given** svc-1 has state WITHDRAWN  
**When** I send PUT /domeBridge/v1/offerings/svc-1 with aiServiceVersion 1.1  
**Then** I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:invalidState

**AC4 (corner)**  
Traces to: DOME-R19, Q11, alignOffering  
**Given** svc-1 has state PUBLISHED with aiServiceVersion 1.0  
**And** DOME fails the first attempt and accepts the first retry  
**When** I send PUT /domeBridge/v1/offerings/svc-1 with aiServiceVersion 1.1  
**Then** GET /domeBridge/v1/offerings/svc-1 later answers state PUBLISHED with aiServiceVersion 1.1 and attempts 2

**AC5 (corner)**  
Traces to: DOME-R19, alignOffering  
**Given** svc-1 has state ALIGNING  
**When** I send PUT /domeBridge/v1/offerings/svc-1 with aiServiceVersion 1.1 and its description  
**Then** I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:invalidState

**AC6 (corner)**  
Traces to: DOME-R19, alignOffering  
**Given** svc-1 has state PUBLISHED  
**And** the DOME publication schema is not in memory  
**And** the Schema Manager cannot provide it  
**When** I send PUT /domeBridge/v1/offerings/svc-1 with aiServiceVersion 1.1 and its description  
**Then** I receive 502 Bad Gateway with problem type urn:problem-type:simpl:domeBridge:schemaNotLoaded  
**And** svc-1 still has state PUBLISHED

**AC7 (corner)**  
Traces to: DOME-R17, alignOffering  
**Given** the onboarding has state DEACTIVATING  
**And** svc-1 has state PUBLISHED  
**When** I send PUT /domeBridge/v1/offerings/svc-1 with aiServiceVersion 1.1 and its description  
**Then** I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:invalidState  
**And** no call reaches DOME

**AC8 (corner)**  
Traces to: DOME-R24, AD-07, alignOffering  
**Given** svc-1 has state ALIGNING  
**And** the replica that worked on it stopped  
**When** its lease expires  
**Then** another replica finishes the alignment
