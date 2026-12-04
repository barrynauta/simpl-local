# OFFB-4: [API] Only one off-boarding attempt per participant runs at a time
- Status: Draft
- Type: Story
- Created: 2026-12-04
- Source: step 3 of the simpl-offboarding experiment (03-user-stories)

## Description and acceptance criteria

**As a**

Governance Authority Representative with role IATTR_M

**I want** to

have the Offboarding service hold a lock per participant while an attempt runs and to answer 409 resourceInUse to a second attempt for the same participant

**So that**

two attempts can never interleave their checks, status changes and revocations.

Note (step 4, C19): the lock is kept in the shared store, so it holds across instances of the Offboarding service, and expires after 120 seconds (twice the overall time limit), so a lock left by a crashed instance is released.

Traces to: OB-R07, BP-OB.01, AD-16, I1, offboardParticipant

Acceptance Criteria:

**AC1** (main)
Traces to: OB-R07, AD-16, offboardParticipant
# GIVEN I am an authenticated user with role IATTR_M\
**And** an off-boarding attempt for participant P is still running\
**When** I invoke POST /v1/participants/{participantId}/offboardings for P\
**Then** I receive a 409 Conflict response with problem type urn:problem-type:simpl:offboarding:resourceInUse\
**And** the running attempt continues and ends with its own result\
**And** my call creates no attempt record and changes nothing

**AC2** (corner)
Traces to: AD-16, offboardParticipant, C19
# GIVEN two calls to POST /v1/participants/{participantId}/offboardings for the same participant P arrive at the same moment, also when they reach two different instances of the Offboarding service\
**When** the Offboarding service handles them\
**Then** exactly one of them runs the checks and answers 201\
**And** the other answers 409 with problem type urn:problem-type:simpl:offboarding:resourceInUse\
**And** exactly one attempt record exists for the two calls

**AC3** (corner)
Traces to: AD-16, OB-R07, offboardParticipant
# GIVEN an earlier attempt for participant P has ended with result STOPPED or INTERRUPTED\
**When** I invoke POST /v1/participants/{participantId}/offboardings for P again\
**Then** the call is not refused with resourceInUse\
**And** a new attempt runs

**AC4** (corner)
Traces to: AD-16, offboardParticipant, C19
# GIVEN an earlier attempt for participant P ended with an error answer (500 or 503), or the instance running it crashed more than 120 seconds ago\
**When** I invoke POST /v1/participants/{participantId}/offboardings for P again\
**Then** the call is not refused with resourceInUse

**AC5** (corner)
Traces to: AD-16, offboardParticipant
# GIVEN an off-boarding attempt for participant P is running\
**When** I invoke POST /v1/participants/{participantId}/offboardings for another participant Q\
**Then** the attempt for Q runs and is not refused with resourceInUse
