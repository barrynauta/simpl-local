# OFFB-13: [API] Participant record carries a life-cycle status
- Status: Draft
- Type: Story
- Created: 2026-12-04
- Source: step 3 of the simpl-offboarding experiment (03-user-stories)

## Description and acceptance criteria

**As a** Governance Authority Representative (role IATTR_M),  
**I want** to see the life-cycle status of every participant: Active, Offboarding or Offboarded,  
**so that** every component can tell whether a participant may still act, and an offboarded participant stays visible instead of being deleted.

Traces to: OB-R06, OB-R15, AD-02, AD-22, I3, I9, getParticipant, listParticipants, getParticipantStatus

### How

Via API, see the status of a participant (ACTIVE, OFFBOARDING, OFFBOARDED) and when it last changed in the participant detail and in the participant list, filter the list on status, and let the Offboarding service read a participant with a service token (scope participant:read) and the Catalogue read only its status (getParticipantStatus, scope participantStatus:read, refined by m23); participants that exist today start as ACTIVE.

### Notes

- *Step 4, C15:* the list is the published listParticipants, now in the step 2 changes file with the filter statuses (several values allowed, an unknown value gives 400). Participants that existed before the change get the time of the migration as statusChangeTimestamp.
- *Validation, decisions 7 and 10:* participantRoles is derived from the participant's identity attributes in the Security Attributes Provider through the mapping table of step 2 (AD-22). The answers getParticipant already has (400, 401, 403, 404, 500) keep the published error form; only the answers this change adds use the D4 form (schema D4Problem).
- *Validation round 2, m8, m14, m15, m23:* participantRoles and agents are always present in the answer; an empty agents list means no agent is recorded, and each agent carries the status of its latest credential (credentialStatus). A user with role APPLICANT reads only the participant it onboarded; any other participant answers 403. The scope participant:read is given to the Offboarding service only; the Catalogue uses the new getParticipantStatus, which answers id and status only (V6 proposed). The answer keeps the published required members (tierOnePublicKey, and credential on list items). The list keeps its published 401, 403 and 500 answers.
- *Factory run 1, A32, C31, 5 Dec 2026:* listParticipants keeps its published paging parameters (page from 0, pageSize 10 by default and at most 100) next to the new filter statuses (A32). AC18 checks the 406 answer of getParticipantStatus (C31).

Acceptance criteria: to be written in step 4.
