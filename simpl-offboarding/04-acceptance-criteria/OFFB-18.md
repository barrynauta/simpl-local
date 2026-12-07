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

## Acceptance criteria

**AC1 (main)**  
Traces to: OB-R01, BP-OB.01, A24, m11, m10  
**Given** I am logged in as Governance Authority Representative with role IATTR_M  
**And** I view the participant list  
**When** a participant in the list has status ACTIVE and isAuthority false  
**Then** I see the Off-board action for that participant next to the revoke and suspend actions

**AC2 (main)**  
Traces to: OB-R01, A24  
**Given** I am logged in with role IATTR_M  
**When** I open the detail page of an ACTIVE participant  
**Then** I see the Off-board action next to the revoke and suspend actions

**AC3 (main)**  
Traces to: OB-R01, BP-OB.01  
**Given** I am logged in with role IATTR_M and view an ACTIVE participant P  
**When** I choose the Off-board action  
**Then** I see the confirmation dialog for the off-boarding of P  
**And** no call to the Offboarding service has been made yet

**AC4 (main)**  
Traces to: OB-R01, AD-10, offboardParticipant, m28, V1  
**Given** the confirmation dialog for participant P is shown  
**When** I give the reason "Participant asked to leave the data space, case GA-2026-114." and confirm  
**Then** the UI sends one POST /v1/participants/{participantId}/offboardings for P with that reason  
**And** when the answer arrives I see the result as described in OFFB-19

**AC5 (main)**  
Traces to: OB-R01, BP-OB.01  
**Given** the confirmation dialog for participant P is shown  
**When** I cancel it  
**Then** no call to the Offboarding service is made  
**And** P is shown with its unchanged status

**AC6 (main)**  
Traces to: OB-R15, OB-R06, OB-R11, AD-17, C20, m10  
**Given** I view the participant list or a participant's detail page  
**When** the participant is OFFBOARDED, has isAuthority true or no isAuthority in the answer, or I am logged in without role IATTR_M (for example with role NOTARY only)  
**Then** the Off-board action is not offered for it

**AC7 (corner)**  
Traces to: OB-R07, ARCHITECTURE.md section 3  
**Given** I am logged in with role IATTR_M  
**When** I view a participant with status OFFBOARDING in the list or on its detail page  
**Then** the repeat off-boarding action is offered for it instead of the Off-board action

**AC8 (corner)**  
Traces to: AD-10, A22, U4, m31  
**Given** I have confirmed the off-boarding of participant P  
**When** the answer has not yet arrived (the service answers within 60 seconds; the UI waits at most 75 seconds)  
**Then** I see that the off-boarding of P is running, until the answer arrives or the 75 seconds have passed

**AC9 (corner)**  
Traces to: OB-R01, OB-R13, m28, V1, U19  
**Given** the confirmation dialog or the repeat confirmation dialog for participant P is shown  
**When** the reason field is empty, holds fewer than 20 characters or only spaces  
**Then** the confirm button is disabled and no call is made  
**And** when I leave the field, I see the error text for the reason next to it, linked to the field for screen readers  
**And** the repeat confirmation shows the field empty, not filled with an earlier reason

**AC10 (corner)**  
Traces to: AD-10, U3, m32  
**Given** the off-boarding of participant P is running  
**When** I press Escape, click outside the dialog, follow a link inside the application or use the browser's Back button  
**Then** the dialog stays open and nothing is cancelled  
**And** for the link and the Back button I am first asked whether to leave, with the text that I will not see the result  
**And** when I reload or close the page, the browser asks first

**AC11 (corner)**  
Traces to: P8, M20  
**Given** I use only the keyboard and confirm the off-boarding of participant P from the participant list  
**When** the dialog moves to running, then to the result, and I close it  
**Then** while running, focus is on the dialog itself; when the result is shown, focus is on its heading  
**And** after Close, focus is on P's organisation link in the list read again, or on the list heading when P is no longer listed  
**And** at no point does focus leave the dialog while it is open
