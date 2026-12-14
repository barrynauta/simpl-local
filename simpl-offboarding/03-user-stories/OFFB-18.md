# OFFB-18: [UI] Governance Authority starts the off-boarding of a participant from the participant list
- Status: Draft
- Type: Story
- Created: 2026-12-04
- Source: step 3 of the simpl-offboarding experiment (03-user-stories)

## Description and acceptance criteria

**As a**

Governance Authority Representative with role IATTR_M, viewing the participant list or a participant's detail page

**I want** to

via UI, choose "Off-board" for one participant, next to revoke and suspend, confirm it in a confirmation dialog, and only then have the off-boarding started; the action is not offered for an Offboarded participant

**So that**

I can remove a participant from the data space where I already manage it, and not by accident.

Note: Screens, texts and navigation are step 5 (A24).

Note (step 4, C20): the Off-board action is also not offered to users without role IATTR_M (for example NOTARY, who can read the list) nor for the governance authority itself (isAuthority).

Traces to: OB-R01, OB-R11, OB-R15, BP-OB.01, AD-10, I1, offboardParticipant

Acceptance criteria: to be written in step 4.
