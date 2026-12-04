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

Acceptance Criteria:

**AC1** (main)
Traces to: OB-R01, BP-OB.01, A24
# GIVEN I am logged in as Governance Authority Representative with role IATTR_M\
**And** I view the participant list\
**When** a participant in the list has status ACTIVE\
**Then** I see the Off-board action for that participant next to the revoke and suspend actions

**AC2** (main)
Traces to: OB-R01, A24
# GIVEN I am logged in with role IATTR_M\
**When** I open the detail page of an ACTIVE participant\
**Then** I see the Off-board action next to the revoke and suspend actions

**AC3** (main)
Traces to: OB-R01, BP-OB.01
# GIVEN I am logged in with role IATTR_M and view an ACTIVE participant P\
**When** I choose the Off-board action\
**Then** I see the confirmation dialog for the off-boarding of P\
**And** no call to the Offboarding service has been made yet

**AC4** (main)
Traces to: OB-R01, AD-10, offboardParticipant
# GIVEN the confirmation dialog for participant P is shown\
**When** I confirm\
**Then** the UI sends one POST /v1/participants/{participantId}/offboardings for P\
**And** when the answer arrives I see the result as described in OFFB-19

**AC5** (main)
Traces to: OB-R01, BP-OB.01
# GIVEN the confirmation dialog for participant P is shown\
**When** I cancel it\
**Then** no call to the Offboarding service is made\
**And** P is shown with its unchanged status

**AC6** (main)
Traces to: OB-R15, OB-R06, OB-R11, AD-17, C20
# GIVEN I view the participant list or a participant's detail page\
**When** the participant is OFFBOARDED or has isAuthority true, or I am logged in without role IATTR_M (for example with role NOTARY only)\
**Then** the Off-board action is not offered for it

**AC7** (corner)
Traces to: OB-R07, ARCHITECTURE.md section 3
# GIVEN I am logged in with role IATTR_M\
**When** I view a participant with status OFFBOARDING in the list or on its detail page\
**Then** the repeat off-boarding action is offered for it instead of the Off-board action

**AC8** (corner)
Traces to: AD-10, A22
# GIVEN I have confirmed the off-boarding of participant P\
**When** the answer has not yet arrived (it can take up to 60 seconds)\
**Then** I see that the off-boarding of P is running
