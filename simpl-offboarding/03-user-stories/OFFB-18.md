# OFFB-18: [UI] Governance Authority starts the off-boarding of a participant from the participant list
- Status: Draft
- Type: Story
- Created: 2026-12-04
- Source: step 3 of the simpl-offboarding experiment (03-user-stories)

## Description and acceptance criteria

**As a** Governance Authority Representative (role IATTR_M), viewing the participant list or a participant's detail page,  
**I want** to start an off-boarding from the participant list, after confirming it and giving a reason,  
**so that** I can remove a participant where I already manage it, and not by accident.

Traces to: OB-R01, OB-R11, OB-R15, BP-OB.01, AD-10, I1, offboardParticipant

### How

Via UI, choose "Off-board" for one participant, next to revoke and suspend, confirm it in a confirmation dialog in which I give a mandatory reason or case reference, and only then have the off-boarding started; the action is not offered for an Offboarded participant.

### Notes

- Screens, texts and navigation are step 5 (A24).
- *Step 4, C20:* the Off-board action is also not offered to users without role IATTR_M (for example NOTARY, who can read the list) nor for the governance authority itself (isAuthority).
- *Validation round 2, m10, m28, M20, m31, m32:* the Off-board action is shown only when isAuthority is present and false (m10). The confirmation asks for a mandatory reason or case reference, 20 to 2000 characters, sent with the call and kept with the attempt (m28, V1 of step 2 proposed; the repeat asks again, U19 proposed). While the off-boarding runs the dialog cannot be closed and leaving asks first, also for in-app navigation (U3, m32). Focus is defined at every state of the dialog (M20).

Acceptance criteria: to be written in step 4.
