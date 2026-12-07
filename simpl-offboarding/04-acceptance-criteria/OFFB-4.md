# OFFB-4: [API] Only one off-boarding attempt per participant runs at a time
- Status: Draft
- Type: Story
- Created: 2026-12-04
- Source: step 3 of the simpl-offboarding experiment (03-user-stories)

## Description and acceptance criteria

**As a** Governance Authority Representative (role IATTR_M),  
**I want** only one off-boarding of the same participant to run at a time,  
**so that** two attempts never mix their checks, status changes and revocations.

Traces to: OB-R07, BP-OB.01, AD-16, I1, offboardParticipant

### How

Have the Offboarding service hold a lock per participant while an attempt runs and to answer 409 resourceInUse to a second attempt for the same participant.

### Notes

- *Step 4, C19:* the lock is kept in the shared store, so it holds across instances of the Offboarding service, and expires after 120 seconds (twice the overall time limit), so a lock left by a crashed instance is released.
- *Validation round 2, M6, m18:* the whole call ends 60 seconds after it started, the change steps included; a change step still running then ends the attempt INTERRUPTED (V3 proposed). The lock carries an owner token, and only its owner releases it. At most one COMPLETED or FORCED end entry and one e-mail exist per participant. The lock is taken after the participant is read, so 404 and 409 invalidState come before 409 resourceInUse (D5 order).
- *Factory run 1, A39, 5 Dec 2026:* when an attempt outlived its lock and a second attempt also reaches the end, the one that cannot record COMPLETED or FORCED ends INTERRUPTED, the participant stays OFFBOARDED, no second e-mail is sent, and its record and log line carry the reason "another attempt completed first" (AC9). The answer of getOffboarding shows it as the member interruptionReason ANOTHER_ATTEMPT_COMPLETED (A42, 6 Dec 2026).

## Acceptance criteria

**AC1 (main)**  
Traces to: OB-R07, AD-16, offboardParticipant  
**Given** I am an authenticated user with role IATTR_M  
**And** an off-boarding attempt for participant P is still running  
**When** I invoke POST /v1/participants/{participantId}/offboardings for P  
**Then** I receive a 409 Conflict response with problem type urn:problem-type:simpl:offboarding:resourceInUse  
**And** the running attempt continues and ends with its own result  
**And** my call creates no attempt record and changes nothing

**AC2 (corner)**  
Traces to: AD-16, offboardParticipant, C19  
**Given** two calls to POST /v1/participants/{participantId}/offboardings for the same participant P arrive at the same moment, also when they reach two different instances of the Offboarding service  
**When** the Offboarding service handles them  
**Then** exactly one of them runs the checks and answers 201  
**And** the other answers 409 with problem type urn:problem-type:simpl:offboarding:resourceInUse  
**And** exactly one attempt record exists for the two calls

**AC3 (corner)**  
Traces to: AD-16, OB-R07, offboardParticipant  
**Given** an earlier attempt for participant P has ended with result STOPPED or INTERRUPTED  
**When** I invoke POST /v1/participants/{participantId}/offboardings for P again  
**Then** the call is not refused with resourceInUse  
**And** a new attempt runs

**AC4 (corner)**  
Traces to: AD-16, offboardParticipant, C19, m30  
**Given** an earlier attempt for participant P ended with an error answer (500 or 503), or the instance running it crashed and more than 120 seconds have passed since that instance took the lock  
**When** I invoke POST /v1/participants/{participantId}/offboardings for P again  
**Then** the call is not refused with resourceInUse

**AC5 (corner)**  
Traces to: AD-16, offboardParticipant  
**Given** an off-boarding attempt for participant P is running  
**When** I invoke POST /v1/participants/{participantId}/offboardings for another participant Q  
**Then** the attempt for Q runs and is not refused with resourceInUse

**AC6 (corner)**  
Traces to: AD-16, offboardParticipant, C19, m30  
**Given** the instance running an attempt for participant P crashed, and less than 120 seconds have passed since it took the lock  
**When** I invoke POST /v1/participants/{participantId}/offboardings for P  
**Then** I receive a 409 Conflict response with problem type urn:problem-type:simpl:offboarding:resourceInUse

**AC7 (corner)**  
Traces to: OB-R07, AD-16, A22, offboardParticipant, M6, V3  
**Given** participant P passes its checks and is set to OFFBOARDING, and the Identity Provider holds the revocation of a credential of P without answering  
**When** I invoke POST /v1/participants/{participantId}/offboardings for P  
**Then** I receive the answer within 60 seconds of my call, with result INTERRUPTED  
**And** P stays OFFBOARDING, OFFBOARDED is not set, and the lock is released

**AC8 (corner)**  
Traces to: AD-16, offboardParticipant, M6  
**Given** attempt A for participant P outlived its lock, and attempt B now holds the lock for P  
**When** attempt A ends  
**Then** the lock of B is not released: a third call for P while B runs gets 409 resourceInUse

**AC9 (corner)**  
Traces to: OB-R12, AD-16, offboardParticipant, M6, A39  
**Given** two attempts for participant P both reach the end of the change steps (one outlived its lock)  
**When** both try to record the end of the attempt  
**Then** at most one end entry with result COMPLETED or FORCED exists for P  
**And** at most one EmailNotification is published for P  
**And** the attempt that does not record COMPLETED or FORCED ends INTERRUPTED, P stays OFFBOARDED, and its record and log line carry the reason "another attempt completed first" (A39)  
**And** getOffboarding for that attempt answers interruptionReason ANOTHER_ATTEMPT_COMPLETED (A42)

**AC10 (corner)**  
Traces to: OB-R15, AD-16, D5, offboardParticipant, m18  
**Given** participant P has status OFFBOARDED, and a lock for P is still held (for example left by a crashed instance)  
**When** I invoke POST /v1/participants/{participantId}/offboardings for P  
**Then** I receive 409 with problem type urn:problem-type:simpl:offboarding:invalidState, not resourceInUse, because the participant is read before the lock is taken
