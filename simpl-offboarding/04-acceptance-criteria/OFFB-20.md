# OFFB-20: [UI] Participant list shows the status of each participant
- Status: Draft
- Type: Story
- Created: 2026-12-04
- Source: step 3 of the simpl-offboarding experiment (03-user-stories)

## Description and acceptance criteria

**As a**

user who may read the participant list (the Governance Authority Representative with role IATTR_M, or a read-only role such as NOTARY), viewing the participant list

**I want** to

via UI, see a status column (Active, Offboarding, Offboarded) in the participant list and the status on the participant's detail page, and filter the list on status; offboarded participants stay in the list; and, with role IATTR_M, see the existing credential actions follow the status: for a participant in Offboarding Revoke stays available and Suspend, Re-activate and Renew are disabled with a reason, for an Offboarded participant all four are disabled with a reason

**So that**

I can see at a glance who is still active, whose off-boarding is unfinished and who has left the data space, and am not offered actions that can only fail.

Note (step 4, C15): the filter uses the parameter statuses of listParticipants, which allows several values.

Note (step 5, U8, U13): the status is information, not an action, so every user who can read the list sees it (U13). The existing actions are disabled, not hidden, following the house pattern; the Identity Provider already refuses re-activation and renewal for a participant that is not Active (AD-06), and an Offboarded participant has no credential left to revoke or suspend (U8).

Traces to: OB-R06, OB-R07, OB-R15, AD-02, AD-06, I3, getParticipant, listParticipants

Acceptance Criteria:

**AC1** (main)
Traces to: OB-R15, AD-02, listParticipants, U13
# GIVEN I am logged in with a role that may read the participant list (IATTR_M, or a read-only role such as NOTARY)\
**When** I view the participant list\
**Then** I see a status column with Active, Offboarding or Offboarded for every participant

**AC2** (main)
Traces to: OB-R15, AD-02, getParticipant
# GIVEN I am logged in with role IATTR_M\
**When** I open the detail page of a participant\
**Then** I see its status

**AC3** (main)
Traces to: OB-R15, Q10, listParticipants, U13
# GIVEN participant P has status OFFBOARDED\
**When** I view the participant list without a filter\
**Then** P is listed with status Offboarded

**AC4** (main)
Traces to: OB-R15, AD-02
# GIVEN the list holds participants with status Active, Offboarding and Offboarded\
**When** I filter the list on status Offboarded\
**Then** only the Offboarded participants are shown

**AC5** (main)
Traces to: OB-R07
# GIVEN participant P has status OFFBOARDING\
**When** I view the participant list\
**Then** P is shown with status Offboarding, which the list does not present as a final state, together with the repeat off-boarding action

**AC6** (corner)
Traces to: AD-02
# GIVEN the list is filtered on status Offboarded\
**When** I clear the filter\
**Then** participants of every status are shown again

**AC7** (corner)
Traces to: AD-02
# GIVEN the list holds participants with status Active, Offboarding and Offboarded\
**When** I filter on Active and Offboarding together\
**Then** the participants of both statuses are shown and no Offboarded one

**AC8** (main)
Traces to: OB-R07, AD-06, U8
# GIVEN I am logged in with role IATTR_M\
**When** I view participant P with status OFFBOARDING in the list or on its detail page\
**Then** Revoke is available for P\
**And** Suspend, and on the detail page Re-activate and Renew, are shown disabled, with the reason that they are not available while the off-boarding is not finished, readable on hover and on keyboard focus

**AC9** (main)
Traces to: OB-R06, OB-R15, AD-06, U8
# GIVEN I am logged in with role IATTR_M\
**When** I view participant P with status OFFBOARDED in the list or on its detail page\
**Then** Revoke and Suspend, and on the detail page Re-activate and Renew, are shown disabled, with the reason that the participant is offboarded, readable on hover and on keyboard focus
