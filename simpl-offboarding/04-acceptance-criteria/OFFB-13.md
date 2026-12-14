# OFFB-13: [API] Participant record carries a life-cycle status
- Status: Draft
- Type: Story
- Created: 2026-12-04
- Source: step 3 of the simpl-offboarding experiment (03-user-stories)

## Description and acceptance criteria

**As a**

Governance Authority Representative with role IATTR_M

**I want** to

via API, see the status of a participant (ACTIVE, OFFBOARDING, OFFBOARDED) and when it last changed in the participant detail and in the participant list, filter the list on status, and let the Offboarding service and the Catalogue read a participant with a service token (scope participant:read); participants that exist today start as ACTIVE

**So that**

every component can tell whether a participant may still act, and an offboarded participant stays visible in the list instead of being deleted.

Note (step 4, C15): the list is the published listParticipants, now in the step 2 changes file with the filter statuses (several values allowed, an unknown value gives 400). Participants that existed before the change get the time of the migration as statusChangeTimestamp.

Traces to: OB-R06, OB-R15, AD-02, I3, I9, getParticipant, listParticipants

Acceptance Criteria:

**AC1** (main)
Traces to: OB-R15, AD-02, I3, getParticipant
# GIVEN I am an authenticated user with role IATTR_M\
**When** I invoke GET /tier1/v2/participants/{participantId} for an existing participant\
**Then** I receive a 200 OK response with status (ACTIVE, OFFBOARDING or OFFBOARDED) and statusChangeTimestamp

**AC2** (main)
Traces to: OB-R15, Q10, AD-02, getParticipant
# GIVEN participant P has status OFFBOARDED\
**When** I invoke GET /tier1/v2/participants/{participantId} for P\
**Then** I receive a 200 OK response with status OFFBOARDED, not a 404

**AC3** (main)
Traces to: OB-R15, AD-02, listParticipants
# GIVEN the data space has participants with status ACTIVE, OFFBOARDING and OFFBOARDED\
**When** I invoke GET /tier1/v2/participants without a status filter\
**Then** every participant is listed with its status, the OFFBOARDED ones included

**AC4** (main)
Traces to: OB-R15, AD-02, listParticipants, C15
# GIVEN the data space has participants with status ACTIVE, OFFBOARDING and OFFBOARDED\
**When** I invoke GET /tier1/v2/participants with the filter statuses set to OFFBOARDED\
**Then** only the OFFBOARDED participants are listed\
**And** with statuses set to ACTIVE and OFFBOARDING, the participants of both statuses are listed and no OFFBOARDED one\
**And** with a statuses value that is not ACTIVE, OFFBOARDING or OFFBOARDED, the answer is 400 Bad Request with problem type urn:problem-type:simpl:identityProvider:invalidInput

**AC5** (main)
Traces to: AD-02, C15
# GIVEN participants that existed before the status was introduced\
**When** the new Identity Provider version is installed and I read them\
**Then** each of them has status ACTIVE\
**And** statusChangeTimestamp is the time of the migration

**AC6** (main)
Traces to: AD-02, I3, I9, getParticipant
# GIVEN a caller with a service token with scope participant:read (the Offboarding service or the Catalogue)\
**When** it invokes GET /tier1/v2/participants/{participantId}\
**Then** it receives a 200 OK response with the status of the participant

**AC7** (main)
Traces to: OB-R14, A4, S2, getParticipant
# GIVEN participant P was onboarded with a participant type that makes it a provider, a consumer or both, or with a participant type that is not known\
**When** I read P through GET /tier1/v2/participants/{participantId}\
**Then** participantRoles holds PROVIDER, CONSUMER, or both respectively\
**And** for a participant type that is not known it holds both PROVIDER and CONSUMER

**AC8** (corner)
Traces to: getParticipant
# GIVEN a caller with a service token without scope participant:read\
**When** it invokes GET /tier1/v2/participants/{participantId}\
**Then** it receives a 403 Forbidden response with problem type urn:problem-type:simpl:identityProvider:accessDenied

**AC9** (corner)
Traces to: getParticipant
# GIVEN no token\
**When** GET /tier1/v2/participants/{participantId} is invoked\
**Then** the answer is 401 Unauthorized with problem type urn:problem-type:simpl:identityProvider:authenticationRequired

**AC10** (corner)
Traces to: getParticipant
# GIVEN I am an authenticated user with role IATTR_M\
**When** I invoke GET /tier1/v2/participants/{participantId} with a participantId that is not a UUID\
**Then** I receive a 400 Bad Request response with problem type urn:problem-type:simpl:identityProvider:invalidInput

**AC11** (corner)
Traces to: getParticipant
# GIVEN I am an authenticated user with role IATTR_M\
**When** I invoke GET /tier1/v2/participants/{participantId} for a participantId that does not exist\
**Then** I receive a 404 Not Found response with problem type urn:problem-type:simpl:identityProvider:resourceNotFound

**AC12** (corner)
Traces to: getParticipant
# GIVEN an unexpected error occurs in the Identity Provider\
**When** I invoke GET /tier1/v2/participants/{participantId}\
**Then** I receive a 500 Internal Server Error response with problem type urn:problem-type:simpl:identityProvider:internalError
