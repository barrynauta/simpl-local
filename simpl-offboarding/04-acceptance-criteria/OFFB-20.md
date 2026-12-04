# OFFB-20: [UI] Participant list shows the status of each participant
- Status: Draft
- Type: Story
- Created: 2026-12-04
- Source: step 3 of the simpl-offboarding experiment (03-user-stories)

## Description and acceptance criteria

**As a**

Governance Authority Representative with role IATTR_M, viewing the participant list

**I want** to

via UI, see a status column (Active, Offboarding, Offboarded) in the participant list and the status on the participant's detail page, and filter the list on status; offboarded participants stay in the list

**So that**

I can see at a glance who is still active, whose off-boarding is unfinished and who has left the data space.

Note (step 4, C15): the filter uses the parameter statuses of listParticipants, which allows several values.

Traces to: OB-R07, OB-R15, AD-02, I3, getParticipant, listParticipants

Acceptance Criteria:

**AC1** (main)
Traces to: OB-R15, AD-02, getParticipant
# GIVEN I am logged in with role IATTR_M\
**When** I view the participant list\
**Then** I see a status column with Active, Offboarding or Offboarded for every participant

**AC2** (main)
Traces to: OB-R15, AD-02, getParticipant
# GIVEN I am logged in with role IATTR_M\
**When** I open the detail page of a participant\
**Then** I see its status

**AC3** (main)
Traces to: OB-R15, Q10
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
