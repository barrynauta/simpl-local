# OFFB-14: [API] Offboarding service changes the participant status
- Status: Draft
- Type: Story
- Created: 2026-12-04
- Source: step 3 of the simpl-offboarding experiment (03-user-stories)

## Description and acceptance criteria

**As** the Offboarding service,  
**I want** to set the participant's status to Offboarding and then to Offboarded in the Identity Provider,  
**so that** the off-boarding can mark the participant, close it for good, and be repeated safely.

Traces to: OB-R05, OB-R06, OB-R07, OB-R15, BP-OB.05, AD-02, AD-04, I4, updateParticipantStatus, createParticipant, O7

### How

Via a service-to-service API (PUT /tier1/v2/participants/{participantId}/status, scope participant:offboard, no end user), move a participant from ACTIVE to OFFBOARDING and from OFFBOARDING to OFFBOARDED; setting the status it already has answers 200 and changes nothing; OFFBOARDED is accepted only when no credential is Valid or Suspended; every other transition between the statuses the body allows (OFFBOARDED to OFFBOARDING, ACTIVE to OFFBOARDED) answers 409 invalidState, and a body with status ACTIVE, which the operation does not accept, answers 400 invalidInput.

### Notes

- *Step 4, C14:* the last rule is reworded to match the OpenAPI: ParticipantStatusUpdate allows only OFFBOARDING and OFFBOARDED, so a body with ACTIVE is invalid input (D5), not a state conflict.
- *Validation round 2, m14, m16, m19, m22:* the operation also answers 406 and 413 in the D4 form; it refuses to set the governance authority itself (isAuthority true) to OFFBOARDING with 409 invalidState (defence in depth for AD-17); the scope participant:offboard is given to the offboarding-be client only; and the status change takes the same lock on the participant record as every operation that issues a credential (OFFB-15).
- *IAA assumptions, 5 Dec 2026, O7, m36:* the published createParticipant answers 409 for an organisation name that another participant holds; that this is the cause of its 409 is assumed. An OFFBOARDED participant no longer counts, so the organisation can be onboarded again as a new participant (OB-R06), and the old participant and its records stay as they are. A participant in any other status still blocks the name. Names are compared by the existing rule of createParticipant. This is an assumed answer, not an answer of the IAA owners; it is to be checked with them before go-live.

## Acceptance criteria

**AC1 (main)**  
Traces to: OB-R07, BP-OB.05, AD-02, updateParticipantStatus  
**Given** the Offboarding service holds a service token with scope participant:offboard  
**And** participant P has status ACTIVE  
**When** it invokes PUT /tier1/v2/participants/{participantId}/status with status OFFBOARDING  
**Then** it receives a 200 OK response with status OFFBOARDING  
**And** statusChangeTimestamp is the time of this change

**AC2 (main)**  
Traces to: OB-R05, OB-R06, AD-02, updateParticipantStatus  
**Given** participant P has status OFFBOARDING and no credential of P is VALID or SUSPENDED  
**When** the Offboarding service invokes PUT /tier1/v2/participants/{participantId}/status with status OFFBOARDED  
**Then** it receives a 200 OK response with status OFFBOARDED

**AC3 (main)**  
Traces to: OB-R05, AD-02, updateParticipantStatus  
**Given** participant P has status OFFBOARDING and one credential of P is VALID or SUSPENDED  
**When** the Offboarding service invokes PUT /tier1/v2/participants/{participantId}/status with status OFFBOARDED  
**Then** it receives a 409 Conflict response with problem type urn:problem-type:simpl:identityProvider:invalidState  
**And** P stays OFFBOARDING

**AC4 (main)**  
Traces to: OB-R06, OB-R15, AD-02, updateParticipantStatus  
**Given** participant P has status OFFBOARDED  
**When** the Offboarding service invokes PUT /tier1/v2/participants/{participantId}/status with status OFFBOARDING  
**Then** it receives a 409 Conflict response with problem type urn:problem-type:simpl:identityProvider:invalidState  
**And** P stays OFFBOARDED

**AC5 (main)**  
Traces to: OB-R07, AD-03, updateParticipantStatus  
**Given** participant P has status ACTIVE  
**When** the Offboarding service invokes PUT /tier1/v2/participants/{participantId}/status with status OFFBOARDED  
**Then** it receives a 409 Conflict response with problem type urn:problem-type:simpl:identityProvider:invalidState  
**And** P stays ACTIVE

**AC6 (main)**  
Traces to: OB-R07, AD-04, updateParticipantStatus  
**Given** participant P has status OFFBOARDING (or OFFBOARDED)  
**When** the Offboarding service invokes PUT /tier1/v2/participants/{participantId}/status with that same status  
**Then** it receives a 200 OK response  
**And** neither the status nor statusChangeTimestamp changes

**AC7 (main)**  
Traces to: AD-02, OB-R11, updateParticipantStatus  
**Given** an end user with any role, IATTR_M included, holds a valid Tier 1 token  
**When** the user invokes PUT /tier1/v2/participants/{participantId}/status  
**Then** the user receives a 403 Forbidden response with problem type urn:problem-type:simpl:identityProvider:accessDenied  
**And** the status does not change

**AC8 (corner)**  
Traces to: AD-02, updateParticipantStatus  
**Given** a caller with a service token that has scope participant:read but not participant:offboard  
**When** it invokes PUT /tier1/v2/participants/{participantId}/status  
**Then** it receives a 403 Forbidden response with problem type urn:problem-type:simpl:identityProvider:accessDenied

**AC9 (corner)**  
Traces to: updateParticipantStatus  
**Given** no token  
**When** PUT /tier1/v2/participants/{participantId}/status is invoked  
**Then** the answer is 401 Unauthorized with problem type urn:problem-type:simpl:identityProvider:authenticationRequired

**AC10 (corner)**  
Traces to: updateParticipantStatus, C14  
**Given** the Offboarding service holds a service token with scope participant:offboard  
**When** it invokes PUT /tier1/v2/participants/{participantId}/status with a body without status, with status ACTIVE or another value that is not OFFBOARDING or OFFBOARDED, with an extra member, or with a participantId that is not a UUID  
**Then** it receives a 400 Bad Request response with problem type urn:problem-type:simpl:identityProvider:invalidInput  
**And** the status does not change

**AC11 (corner)**  
Traces to: updateParticipantStatus  
**Given** the Offboarding service holds a service token with scope participant:offboard  
**When** it invokes PUT /tier1/v2/participants/{participantId}/status with a body that is not sent as application/json  
**Then** it receives a 415 Unsupported Media Type response with problem type urn:problem-type:simpl:identityProvider:unsupportedMediaType

**AC12 (corner)**  
Traces to: updateParticipantStatus  
**Given** the Offboarding service holds a service token with scope participant:offboard  
**When** it invokes PUT /tier1/v2/participants/{participantId}/status for a participantId that does not exist  
**Then** it receives a 404 Not Found response with problem type urn:problem-type:simpl:identityProvider:resourceNotFound

**AC13 (corner)**  
Traces to: AD-05, updateParticipantStatus  
**Given** participant P has status OFFBOARDING and its only credentials are EXPIRED or REVOKED  
**When** the Offboarding service sets status OFFBOARDED  
**Then** it receives 200 OK, because EXPIRED and REVOKED credentials do not block the change

**AC14 (corner)**  
Traces to: updateParticipantStatus  
**Given** the store of the Identity Provider is unavailable  
**When** the Offboarding service invokes PUT /tier1/v2/participants/{participantId}/status  
**Then** it receives a 503 Service Unavailable response with problem type urn:problem-type:simpl:identityProvider:dependencyUnavailable  
**And** the status does not change

**AC15 (corner)**  
Traces to: updateParticipantStatus  
**Given** an unexpected error occurs in the Identity Provider  
**When** the Offboarding service invokes PUT /tier1/v2/participants/{participantId}/status  
**Then** it receives a 500 Internal Server Error response with problem type urn:problem-type:simpl:identityProvider:internalError

**AC16 (corner)**  
Traces to: OB-R01, AD-17, updateParticipantStatus, ARCH-31, m16  
**Given** participant G has isAuthority true and status ACTIVE  
**When** a caller with scope participant:offboard invokes PUT /tier1/v2/participants/{participantId}/status with status OFFBOARDING for G  
**Then** it receives a 409 Conflict response with problem type urn:problem-type:simpl:identityProvider:invalidState  
**And** G stays ACTIVE

**AC17 (corner)**  
Traces to: AD-15, D5, updateParticipantStatus, m14  
**Given** a caller with scope participant:offboard  
**When** it invokes PUT /tier1/v2/participants/{participantId}/status with an Accept header that allows neither application/json nor application/problem+json  
**Then** it receives a 406 Not Acceptable response with problem type urn:problem-type:simpl:identityProvider:notAcceptable and the status does not change

**AC18 (corner)**  
Traces to: AD-15, D5, updateParticipantStatus, m14  
**Given** a caller with scope participant:offboard  
**When** it invokes PUT /tier1/v2/participants/{participantId}/status with a body larger than the operation accepts  
**Then** it receives a 413 Payload Too Large response with problem type urn:problem-type:simpl:identityProvider:payloadTooLarge and the status does not change

**AC19 (corner)**  
Traces to: AD-15, D4, updateParticipantStatus, decision 7, m31  
**Given** any call to PUT /tier1/v2/participants/{participantId}/status that is refused with a 4xx or 5xx status  
**When** I read the answer  
**Then** its content type is application/problem+json and the body has exactly the members type, title, status, detail and instance, with a type starting urn:problem-type:simpl:identityProvider:

**AC20 (main)**  
Traces to: OB-R06, OB-R15, createParticipant, O7, m36  
**Given** participant P with organization ACME Corp has status OFFBOARDED  
**When** a new participant is created through createParticipant (POST /tier1/v2/participants, as published) with organization ACME Corp  
**Then** the answer is 201 Created with a new participant Q, whose id is not the id of P and whose status is ACTIVE  
**And** P keeps its id, status OFFBOARDED, statusChangeTimestamp, revoked credentials and recorded agents unchanged  
**And** Q holds none of the credentials or agents of P

**AC21 (main)**  
Traces to: OB-R06, createParticipant, O7, m36  
**Given** participant P with organization ACME Corp has status ACTIVE  
**When** createParticipant is invoked with organization ACME Corp  
**Then** the answer is 409 Conflict, in the published form  
**And** no participant is created and P is unchanged

**AC22 (corner)**  
Traces to: OB-R06, createParticipant, O7  
**Given** participant P with organization ACME Corp has status OFFBOARDED  
**When** createParticipant is invoked with an organization that the existing rule of createParticipant takes as the same name as ACME Corp  
**Then** the answer is 201 Created with a new participant, as in AC20  
**And** the names are compared by the existing rule of createParticipant; off-boarding adds no rule of its own (for example on case or spaces)

**AC23 (corner)**  
Traces to: OB-R06, OB-R15, createParticipant, O7  
**Given** participants P1 and P2 both have organization ACME Corp and status OFFBOARDED (the organisation was onboarded again and off-boarded again)  
**When** createParticipant is invoked with organization ACME Corp  
**Then** the answer is 201 Created with a new participant P3  
**And** P1 and P2 are unchanged and stay in the participant list with status OFFBOARDED

**AC24 (corner)**  
Traces to: OB-R06, OB-R07, createParticipant, O7  
**Given** participant P with organization ACME Corp has status OFFBOARDING (an interrupted off-boarding not yet repeated)  
**When** createParticipant is invoked with organization ACME Corp  
**Then** the answer is 409 Conflict, in the published form, and no participant is created  
**And** once a repeated off-boarding has set P to OFFBOARDED, the same call answers 201 Created, as in AC20

**AC25 (corner)**  
Traces to: OB-R06, createParticipant, O7  
**Given** participant P with organization ACME Corp has status OFFBOARDED  
**And** participant Q with organization ACME Corp, onboarded again after P, has status ACTIVE  
**When** createParticipant is invoked with organization ACME Corp  
**Then** the answer is 409 Conflict, in the published form, because Q holds the name  
**And** no participant is created and P and Q are unchanged
