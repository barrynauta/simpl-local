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

Acceptance criteria: to be written in step 4.
