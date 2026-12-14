# OFFB-13: [API] Participant record carries a life-cycle status
- Status: Draft
- Type: Story
- Created: 2026-12-04
- Source: step 3 of the simpl-offboarding experiment (03-user-stories)

## Description and acceptance criteria

**As a**

Governance Authority Representative with role IATTR_M

**I want** to

via API, see the status of a participant (ACTIVE, OFFBOARDING, OFFBOARDED) and when it last changed in the participant detail and in the participant list, filter the list on status, and let the Offboarding service and the Catalogue read a participant with a service token (scope participant:read); participants that exist today start as ACTIVE

**So that**

every component can tell whether a participant may still act, and an offboarded participant stays visible in the list instead of being deleted.

Note (step 4, C15): the list is the published listParticipants, now in the step 2 changes file with the filter statuses (several values allowed, an unknown value gives 400). Participants that existed before the change get the time of the migration as statusChangeTimestamp.

Traces to: OB-R06, OB-R15, AD-02, I3, I9, getParticipant, listParticipants

Acceptance criteria: to be written in step 4.
