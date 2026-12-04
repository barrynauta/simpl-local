# OFFB-9: [API] An interrupted off-boarding can be repeated until the participant is Offboarded
- Status: Draft
- Type: Story
- Created: 2026-12-04
- Source: step 3 of the simpl-offboarding experiment (03-user-stories)

## Description and acceptance criteria

**As a**

Governance Authority Representative with role IATTR_M

**I want** to

receive 201 with result INTERRUPTED and participant status OFFBOARDING when not every credential could be revoked, and, when I repeat the off-boarding of a participant in Offboarding, have the Offboarding service skip the checks, revoke only the credentials still Valid or Suspended and set Offboarded; every step is idempotent

**So that**

a participant in Offboarding can always reach Offboarded, and Offboarding is never left as a final state.

Traces to: OB-R05, OB-R07, BP-OB.05, AD-04, AD-05, I1, I4, I5, I6, offboardParticipant, updateParticipantStatus

Acceptance criteria: to be written in step 4.
