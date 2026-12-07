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

Acceptance criteria: to be written in step 4.
