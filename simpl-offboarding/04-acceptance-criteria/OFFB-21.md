# OFFB-21: [API] Catalogue counts the active resource descriptions of a participant
- Status: Deferred (ADR-002, proposed 7 Dec 2026)
- Type: Story
- Created: 2026-12-04
- Source: step 3 of the simpl-offboarding experiment (03-user-stories)

## Description and acceptance criteria

**As** the Offboarding service,  
**I want** the Catalogue to tell me how many active resource descriptions a participant has,  
**so that** I can verify that a provider has no published offer left before it is off-boarded.

Traces to: OB-R03, OB-R09, BP-OB.03, AD-08, I8, getActiveResourceDescriptionSummary

### How

Via a service-to-service API (GET /v1/participants/{participantId}/activeResourceDescriptionSummary, scope resourceDescription:read), get the number of self-descriptions whose issuer is the participant and whose status is active or deprecated (revoked and eol do not count), with the Identity Provider id translated to the catalogue's issuer id; a participant without descriptions gets 0, not 404.

### Notes

- *Step 4, C21:* a participant whose id cannot be translated to an issuer id (no credential subject, never held a credential) gets 0. Descriptions submitted and waiting for approval are not counted, because they are not published; OFFB-22 stops them from being approved afterwards.
- *Validation, decision 9, reverses the first half of C21:* a participant whose id cannot be translated to an issuer id answers 409 invalidState, never 0. Whether to count by issuer or by the participant id claim in the description is open with the catalogue owners (O3).
- *ADR-002, proposed 7 Dec 2026:* deferred. Off-boarding moves into the participant life cycle of the Identity Provider and the Governance Authority does the pre-checks by hand, as requested in May 2026; this story comes back only with option C of ADR-002 (an event-fed read model). Its criteria are kept and retired by ADR-002.

## Acceptance criteria

All criteria below are retired by ADR-002 (proposed 7 Dec 2026): kept for option C, not live.

**AC1 (main)**  
Traces to: OB-R03, OB-R09, Q4, AD-08, A6, getActiveResourceDescriptionSummary, C21  
**Given** participant P issued resource descriptions in the catalogue with status active (2), deprecated (1), revoked (1) and eol (1), and has one more submitted and waiting for approval  
**And** the caller has a service token with scope resourceDescription:read  
**When** it invokes GET /v1/participants/{participantId}/activeResourceDescriptionSummary for P  
**Then** it receives a 200 OK response with participantId P, active 3 and countedAt

**AC2 (main)**  
Traces to: OB-R03, AD-08, getActiveResourceDescriptionSummary, C21, decision 9  
**Given** the id of participant P translates to an issuer id, and P has no resource description in the catalogue  
**When** the caller invokes GET /v1/participants/{participantId}/activeResourceDescriptionSummary for P  
**Then** it receives a 200 OK response with active 0, not a 404

**AC3 (main)**  
Traces to: OB-R03, AD-08, A3, getActiveResourceDescriptionSummary  
**Given** participant P has 1 active resource description and participant Q has 4  
**When** the caller asks the summary for P  
**Then** active is 1, because only descriptions whose issuer id is the one derived from the credential subject of P are counted (if the catalogue owners confirm the participant id claim instead, O3, the claim takes the place of the issuer id here)

**AC4 (corner)**  
Traces to: getActiveResourceDescriptionSummary  
**Given** a caller with a service token without scope resourceDescription:read  
**When** it invokes GET /v1/participants/{participantId}/activeResourceDescriptionSummary  
**Then** it receives a 403 Forbidden response with problem type urn:problem-type:simpl:catalogue:accessDenied

**AC5 (corner)**  
Traces to: getActiveResourceDescriptionSummary  
**Given** no token  
**When** GET /v1/participants/{participantId}/activeResourceDescriptionSummary is invoked  
**Then** the answer is 401 Unauthorized with problem type urn:problem-type:simpl:catalogue:authenticationRequired

**AC6 (corner)**  
Traces to: getActiveResourceDescriptionSummary  
**Given** a caller with scope resourceDescription:read  
**When** it invokes GET /v1/participants/{participantId}/activeResourceDescriptionSummary with a participantId that is not a UUID  
**Then** it receives a 400 Bad Request response with problem type urn:problem-type:simpl:catalogue:invalidInput

**AC7 (corner)**  
Traces to: getActiveResourceDescriptionSummary  
**Given** a caller with scope resourceDescription:read  
**When** it invokes the operation with an Accept header that allows neither application/json nor application/problem+json  
**Then** it receives a 406 Not Acceptable response with problem type urn:problem-type:simpl:catalogue:notAcceptable

**AC8 (corner)**  
Traces to: OB-R08, getActiveResourceDescriptionSummary  
**Given** the catalogue store cannot be read  
**When** a caller with scope resourceDescription:read invokes the operation  
**Then** it receives a 503 Service Unavailable response with problem type urn:problem-type:simpl:catalogue:dependencyUnavailable and no count

**AC9 (corner)**  
Traces to: getActiveResourceDescriptionSummary  
**Given** an unexpected error occurs in the Catalogue  
**When** a caller with scope resourceDescription:read invokes the operation  
**Then** it receives a 500 Internal Server Error response with problem type urn:problem-type:simpl:catalogue:internalError

**AC10 (corner)**  
Traces to: AD-08, getActiveResourceDescriptionSummary  
**Given** any call to the operation  
**When** it answers 200  
**Then** the body has exactly the members participantId, active and countedAt  
**And** no resource description changes status because of the call

**AC11 (main)**  
Traces to: OB-R03, OB-R08, AD-08, getActiveResourceDescriptionSummary, decision 9  
**Given** the id of participant P cannot be translated to an issuer id (for example no credential subject)  
**When** a caller with scope resourceDescription:read invokes GET /v1/participants/{participantId}/activeResourceDescriptionSummary for P  
**Then** it receives a 409 Conflict response with problem type urn:problem-type:simpl:catalogue:invalidState and no count  
**And** never a 200 response with active 0

**AC12 (corner)**  
Traces to: AD-15, D4, getActiveResourceDescriptionSummary, m31  
**Given** any call to GET /v1/participants/{participantId}/activeResourceDescriptionSummary that the service itself refuses with a 4xx or 5xx status  
**When** I read the answer  
**Then** its content type is application/problem+json and the body has exactly the members type, title, status, detail and instance, with a type starting urn:problem-type:simpl:catalogue:
