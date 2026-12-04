# OFFB-2: [API] Only the Governance Authority role IATTR_M may off-board a participant
- Status: Draft
- Type: Story
- Created: 2026-12-04
- Source: step 3 of the simpl-offboarding experiment (03-user-stories)

## Description and acceptance criteria

**As a**

Governance Authority Representative with role IATTR_M

**I want** to

have the Offboarding service accept an off-boarding only from a caller with role IATTR_M, validated again behind the Tier 1 gateway, and to refuse every other caller (401 without a valid token, 403 accessDenied without the role) before anything is checked or changed

**So that**

only the role that may revoke credentials can remove a participant from the data space.

Traces to: OB-R11, OB-R13, BP-OB.01, AD-11, I1, offboardParticipant

Acceptance criteria: to be written in step 4.
