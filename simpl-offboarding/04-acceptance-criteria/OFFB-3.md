# OFFB-3: [API] Off-boarding is refused for an unknown participant, an offboarded participant or the governance authority
- Status: Draft
- Type: Story
- Created: 2026-12-04
- Source: step 3 of the simpl-offboarding experiment (03-user-stories)

## Description and acceptance criteria

**As a** Governance Authority Representative (role IATTR_M),  
**I want** the off-boarding to be refused for a participant that does not exist, that is already Offboarded, or that is the governance authority itself,  
**so that** an offboarded participant cannot be off-boarded again or reactivated, and the data space never loses its authority.

Traces to: OB-R01, OB-R06, OB-R15, BP-OB.01, AD-02, AD-17, I1, I3, offboardParticipant, getParticipant

### How

Have the Offboarding service answer 404 resourceNotFound for a participant that does not exist, and 409 invalidState for a participant that is already Offboarded or that is the governance authority itself (isAuthority), without checking or changing anything.

### Notes

- *Validation round 2, M5, m18, V1:* the order is the D5 order: token, role, body (415, 413, 400 for a missing or invalid reason), participant read (404, then 409 invalidState), then the lock (409 resourceInUse, OFFB-4). 503 is given only before any change: when the participant cannot be read, when the start entry cannot be written, or when setting OFFBOARDING fails and the status read back is still ACTIVE (AD-24, V2 proposed). After the Offboarding mark no 503 is given, except in two cases (factory run 1, A38, 5 Dec 2026): the read-back after a failed Offboarding mark also fails (AC15), or the store is lost after changes were made (OFFB-11 AC18); the recovery job then writes the record. A wrong HTTP method on any path of the Offboarding API answers 405 methodNotAllowed (A31, AC16).

## Acceptance criteria

**AC1 (main)**  
Traces to: OB-R01, BP-OB.01, AD-03, offboardParticipant  
**Given** I am an authenticated user with role IATTR_M  
**And** no participant with the given participantId exists in the Identity Provider  
**When** I invoke POST /v1/participants/{participantId}/offboardings  
**Then** I receive a 404 Not Found response with problem type urn:problem-type:simpl:offboarding:resourceNotFound  
**And** no check is run and no attempt is recorded

**AC2 (main)**  
Traces to: OB-R06, OB-R15, AD-02, offboardParticipant  
**Given** I am an authenticated user with role IATTR_M  
**And** participant P has status OFFBOARDED  
**When** I invoke POST /v1/participants/{participantId}/offboardings for P  
**Then** I receive a 409 Conflict response with problem type urn:problem-type:simpl:offboarding:invalidState  
**And** no Contract Manager, Catalogue, Users and Roles or status change is called, no credential is touched and no e-mail is queued  
**And** no attempt is recorded and P stays OFFBOARDED

**AC3 (main)**  
Traces to: OB-R01, AD-17, A17, offboardParticipant  
**Given** I am an authenticated user with role IATTR_M  
**And** participant G has isAuthority true and status ACTIVE  
**When** I invoke POST /v1/participants/{participantId}/offboardings for G  
**Then** I receive a 409 Conflict response with problem type urn:problem-type:simpl:offboarding:invalidState  
**And** no check is run, G stays ACTIVE and none of its credentials is touched

**AC4 (corner)**  
Traces to: AD-15, D5, offboardParticipant  
**Given** I am an authenticated user with role IATTR_M  
**When** I invoke POST /v1/participants/{participantId}/offboardings with a participantId that is not a UUID  
**Then** I receive a 400 Bad Request response with problem type urn:problem-type:simpl:offboarding:invalidInput  
**And** the Identity Provider is not called

**AC5 (corner)**  
Traces to: AD-15, offboardParticipant  
**Given** I am an authenticated user with role IATTR_M  
**When** I invoke POST /v1/participants/{participantId}/offboardings with an Accept header that allows neither application/json nor application/problem+json  
**Then** I receive a 406 Not Acceptable response with problem type urn:problem-type:simpl:offboarding:notAcceptable  
**And** nothing is checked or changed

**AC6 (main)**  
Traces to: OB-R04, A19, BP-OB.01, AD-03, offboardParticipant, C8, m30  
**Given** I am an authenticated user with role IATTR_M  
**And** the Identity Provider cannot be reached when the Offboarding service reads participant P  
**When** I invoke POST /v1/participants/{participantId}/offboardings for P  
**Then** I receive a 503 Service Unavailable response with problem type urn:problem-type:simpl:offboarding:dependencyUnavailable  
**And** P stays ACTIVE, no credential is touched and no attempt is recorded  
**And** one structured log line with a correlation id is written for the call

**AC7 (main)**  
Traces to: OB-R07, A19, AD-03, AD-24, offboardParticipant, C9, M5, V2  
**Given** I am an authenticated user with role IATTR_M  
**And** the Offboarding service's own store is unavailable, so the start entry of the attempt cannot be written  
**When** I invoke POST /v1/participants/{participantId}/offboardings for an ACTIVE participant P whose checks pass, or for a participant Q in OFFBOARDING whose remaining credentials can be revoked  
**Then** I receive a 503 Service Unavailable response with problem type urn:problem-type:simpl:offboarding:dependencyUnavailable  
**And** P stays ACTIVE, Q stays OFFBOARDING, and no credential or account of either is touched  
**And** a repeat for Q once the store is back ends with result COMPLETED

**AC8 (corner)**  
Traces to: AD-15, D4, offboardParticipant  
**Given** any call to POST /v1/participants/{participantId}/offboardings that is refused with a 4xx or 5xx status  
**When** I read the answer  
**Then** its content type is application/problem+json  
**And** the body has exactly the members type, title, status, detail and instance  
**And** status equals the HTTP status code and instance matches urn:uuid: followed by a UUID  
**And** the body holds no stack trace or internal host name

**AC9 (main)**  
Traces to: OB-R04, A19, BP-OB.05, AD-03, AD-24, offboardParticipant, C8, M5, m30, V2  
**Given** I am an authenticated user with role IATTR_M, and participant P is ACTIVE and passes its checks  
**And** the Identity Provider answers 503 when the Offboarding service sets P to OFFBOARDING, and reading P back shows status ACTIVE  
**When** I invoke POST /v1/participants/{participantId}/offboardings for P  
**Then** I receive a 503 Service Unavailable response with problem type urn:problem-type:simpl:offboarding:dependencyUnavailable  
**And** P stays ACTIVE and no credential is touched  
**And** no attempt is recorded: the start entry is closed as void and getOffboarding answers 404 for its id

**AC10 (corner)**  
Traces to: A19, AD-03, offboardParticipant, C9, m30  
**Given** I am an authenticated user with role IATTR_M, and participant P is ACTIVE  
**And** an unexpected error occurs in the Offboarding service before P is set to OFFBOARDING  
**When** I invoke POST /v1/participants/{participantId}/offboardings for P  
**Then** I receive a 500 Internal Server Error response with problem type urn:problem-type:simpl:offboarding:internalError  
**And** P stays ACTIVE, no credential is touched and no attempt is recorded  
**And** one structured log line with a correlation id is written for the call

**AC11 (corner)**  
Traces to: OB-R07, AD-24, offboardParticipant, M5, V2  
**Given** participant P is ACTIVE and passes its checks  
**And** the call that sets P to OFFBOARDING times out, but the Identity Provider has made the change  
**When** I invoke POST /v1/participants/{participantId}/offboardings for P  
**Then** the Offboarding service reads the status of P back, finds OFFBOARDING and goes on with the suspension and revocation  
**And** it never answers 503 or reports that nothing changed

**AC12 (corner)**  
Traces to: OB-R13, AD-11, AD-15, D5, offboardParticipant, m28, V1  
**Given** I am an authenticated user with role IATTR_M, and participant P is ACTIVE  
**When** I invoke POST /v1/participants/{participantId}/offboardings for P with a body without reason, with a reason shorter than 20 or longer than 2000 characters, or with a reason of spaces only  
**Then** I receive a 400 Bad Request response with problem type urn:problem-type:simpl:offboarding:invalidInput  
**And** the Identity Provider is not called, nothing is checked or changed and no attempt is recorded

**AC13 (corner)**  
Traces to: OB-R13, AD-11, AD-15, D5, offboardParticipant, m28, V1  
**Given** I am an authenticated user with role IATTR_M, and participant P is ACTIVE  
**When** I invoke POST /v1/participants/{participantId}/offboardings for P with a body that is not sent as application/json  
**Then** I receive a 415 Unsupported Media Type response with problem type urn:problem-type:simpl:offboarding:unsupportedMediaType  
**And** the Identity Provider is not called, nothing is checked or changed and no attempt is recorded

**AC14 (corner)**  
Traces to: OB-R13, AD-11, AD-15, D5, offboardParticipant, m28, V1  
**Given** I am an authenticated user with role IATTR_M, and participant P is ACTIVE  
**When** I invoke POST /v1/participants/{participantId}/offboardings for P with a body larger than the operation accepts  
**Then** I receive a 413 Payload Too Large response with problem type urn:problem-type:simpl:offboarding:payloadTooLarge  
**And** the Identity Provider is not called, nothing is checked or changed and no attempt is recorded

**AC15 (corner)**  
Traces to: OB-R13, AD-24, offboardParticipant, A38, V2  
**Given** I am an authenticated user with role IATTR_M, and participant P is ACTIVE and passes its checks  
**And** the Identity Provider answers 503 when the Offboarding service sets P to OFFBOARDING, and reading P back fails too  
**When** I invoke POST /v1/participants/{participantId}/offboardings for P  
**Then** I receive a 503 Service Unavailable response with problem type urn:problem-type:simpl:offboarding:dependencyUnavailable  
**And** the start entry of the attempt stays open, and once the lock has expired the recovery job reads the status of P again and closes it: as void when P is still ACTIVE, otherwise as recovered

**AC16 (corner)**  
Traces to: AD-15, D4, offboardParticipant, getOffboarding, createForcedOffboardingRequest, listForcedOffboardingRequests, confirmForcedOffboardingRequest, cancelForcedOffboardingRequest, A31  
**Given** I am an authenticated user with role IATTR_M  
**When** I call a path of the Offboarding API with a method the path does not declare (for example DELETE /v1/participants/{participantId}/offboardings)  
**Then** I receive a 405 Method Not Allowed response with problem type urn:problem-type:simpl:offboarding:methodNotAllowed in the D4 form (application/problem+json with exactly type, title, status, detail and instance)  
**And** nothing is checked or changed, and no attempt or forced request is recorded
