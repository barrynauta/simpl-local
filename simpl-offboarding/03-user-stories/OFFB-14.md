# OFFB-14: [API] Offboarding service changes the participant status
- Status: Draft
- Type: Story
- Created: 2026-12-04
- Source: step 3 of the simpl-offboarding experiment (03-user-stories)

## Description and acceptance criteria

**As**

the Offboarding service

**I want** to

via a service-to-service API (PUT /tier1/v2/participants/{participantId}/status, scope participant:offboard, no end user), move a participant from ACTIVE to OFFBOARDING and from OFFBOARDING to OFFBOARDED; setting the status it already has answers 200 and changes nothing; OFFBOARDED is accepted only when no credential is Valid or Suspended; every other transition, including any way back to ACTIVE, answers 409 invalidState

**So that**

the off-boarding can mark the participant, close it for good, and be repeated safely.

Traces to: OB-R05, OB-R06, OB-R07, OB-R15, BP-OB.05, AD-02, AD-04, I4, updateParticipantStatus

Acceptance criteria: to be written in step 4.
