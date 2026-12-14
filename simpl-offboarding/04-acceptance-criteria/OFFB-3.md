# OFFB-3: [API] Off-boarding is refused for an unknown participant, an offboarded participant or the governance authority
- Status: Draft
- Type: Story
- Created: 2026-12-04
- Source: step 3 of the simpl-offboarding experiment (03-user-stories)

## Description and acceptance criteria

**As a**

Governance Authority Representative with role IATTR_M

**I want** to

have the Offboarding service answer 404 resourceNotFound for a participant that does not exist, and 409 invalidState for a participant that is already Offboarded or that is the governance authority itself (isAuthority), without checking or changing anything

**So that**

an offboarded participant cannot be off-boarded again or reactivated, and the data space never loses its authority.

Traces to: OB-R01, OB-R06, OB-R15, BP-OB.01, AD-02, AD-17, I1, I3, offboardParticipant, getParticipant

Acceptance Criteria:

**AC1** (main)
Traces to: OB-R01, BP-OB.01, AD-03, offboardParticipant
# GIVEN I am an authenticated user with role IATTR_M\
**And** no participant with the given participantId exists in the Identity Provider\
**When** I invoke POST /v1/participants/{participantId}/offboardings\
**Then** I receive a 404 Not Found response with problem type urn:problem-type:simpl:offboarding:resourceNotFound\
**And** no check is run and no attempt is recorded

**AC2** (main)
Traces to: OB-R06, OB-R15, AD-02, offboardParticipant
# GIVEN I am an authenticated user with role IATTR_M\
**And** participant P has status OFFBOARDED\
**When** I invoke POST /v1/participants/{participantId}/offboardings for P\
**Then** I receive a 409 Conflict response with problem type urn:problem-type:simpl:offboarding:invalidState\
**And** no Contract Manager, Catalogue, Users and Roles or status change is called, no credential is touched and no e-mail is queued\
**And** no attempt is recorded and P stays OFFBOARDED

**AC3** (main)
Traces to: OB-R01, AD-17, A17, offboardParticipant
# GIVEN I am an authenticated user with role IATTR_M\
**And** participant G has isAuthority true and status ACTIVE\
**When** I invoke POST /v1/participants/{participantId}/offboardings for G\
**Then** I receive a 409 Conflict response with problem type urn:problem-type:simpl:offboarding:invalidState\
**And** no check is run, G stays ACTIVE and none of its credentials is touched

**AC4** (corner)
Traces to: AD-15, D5, offboardParticipant
# GIVEN I am an authenticated user with role IATTR_M\
**When** I invoke POST /v1/participants/{participantId}/offboardings with a participantId that is not a UUID\
**Then** I receive a 400 Bad Request response with problem type urn:problem-type:simpl:offboarding:invalidInput\
**And** the Identity Provider is not called

**AC5** (corner)
Traces to: AD-15, offboardParticipant
# GIVEN I am an authenticated user with role IATTR_M\
**When** I invoke POST /v1/participants/{participantId}/offboardings with an Accept header that allows neither application/json nor application/problem+json\
**Then** I receive a 406 Not Acceptable response with problem type urn:problem-type:simpl:offboarding:notAcceptable\
**And** nothing is checked or changed

**AC6** (corner)
Traces to: OB-R04, A19, BP-OB.05, AD-03, offboardParticipant, C8, C9
# GIVEN I am an authenticated user with role IATTR_M\
**And** the Identity Provider cannot be reached when the Offboarding service reads participant P, or every applicable check of P passes and the Identity Provider answers 503 when the Offboarding service sets P to OFFBOARDING\
**When** I invoke POST /v1/participants/{participantId}/offboardings for P\
**Then** I receive a 503 Service Unavailable response with problem type urn:problem-type:simpl:offboarding:dependencyUnavailable\
**And** P stays ACTIVE, no credential is touched and no attempt is recorded\
**And** one structured log line with a correlation id is written for the call\
**And** when instead an unexpected error occurs in the Offboarding service before P is set to OFFBOARDING, I receive a 500 Internal Server Error response with problem type urn:problem-type:simpl:offboarding:internalError, with the same effects

**AC7** (corner)
Traces to: A19, AD-03, AD-13, offboardParticipant, C9
# GIVEN I am an authenticated user with role IATTR_M\
**And** the Offboarding service's own store is unavailable\
**When** I invoke POST /v1/participants/{participantId}/offboardings for an ACTIVE participant P, or for a participant Q in OFFBOARDING whose remaining credentials can be revoked\
**Then** I receive a 503 Service Unavailable response with problem type urn:problem-type:simpl:offboarding:dependencyUnavailable\
**And** P stays ACTIVE and none of its credentials is touched\
**And** Q is not set to OFFBOARDED and stays OFFBOARDING, so a repeat once the store is back ends with result COMPLETED

**AC8** (corner)
Traces to: AD-15, D4, offboardParticipant
# GIVEN any call to POST /v1/participants/{participantId}/offboardings that is refused with a 4xx or 5xx status\
**When** I read the answer\
**Then** its content type is application/problem+json\
**And** the body has exactly the members type, title, status, detail and instance\
**And** status equals the HTTP status code and instance matches urn:uuid: followed by a UUID\
**And** the body holds no stack trace or internal host name
