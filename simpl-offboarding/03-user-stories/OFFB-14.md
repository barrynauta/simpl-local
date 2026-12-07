# OFFB-14: [API] Offboarding service changes the participant status
- Status: Draft
- Type: Story
- Created: 2026-12-04
- Source: step 3 of the simpl-offboarding experiment (03-user-stories)

## Description and acceptance criteria

**As** the Offboarding service,  
**I want** to set the participant's status to Offboarding and then to Offboarded in the Identity Provider,  
**so that** the off-boarding can mark the participant, close it for good, and be repeated safely.

Traces to: OB-R05, OB-R06, OB-R07, OB-R15, BP-OB.05, AD-02, AD-04, I4, updateParticipantStatus, createParticipant, O7

### How

Via a service-to-service API (PUT /tier1/v2/participants/{participantId}/status, scope participant:offboard, no end user), move a participant from ACTIVE to OFFBOARDING and from OFFBOARDING to OFFBOARDED; setting the status it already has answers 200 and changes nothing; OFFBOARDED is accepted only when no credential is Valid or Suspended; every other transition between the statuses the body allows (OFFBOARDED to OFFBOARDING, ACTIVE to OFFBOARDED) answers 409 invalidState, and a body with status ACTIVE, which the operation does not accept, answers 400 invalidInput.

### Notes

- *Step 4, C14:* the last rule is reworded to match the OpenAPI: ParticipantStatusUpdate allows only OFFBOARDING and OFFBOARDED, so a body with ACTIVE is invalid input (D5), not a state conflict.
- *Validation round 2, m14, m16, m19, m22:* the operation also answers 406 and 413 in the D4 form; it refuses to set the governance authority itself (isAuthority true) to OFFBOARDING with 409 invalidState (defence in depth for AD-17); the scope participant:offboard is given to the offboarding-be client only; and the status change takes the same lock on the participant record as every operation that issues a credential (OFFB-15).
- *IAA assumptions, 5 Dec 2026, O7, m36:* the published createParticipant answers 409 for an organisation name that another participant holds; that this is the cause of its 409 is assumed. An OFFBOARDED participant no longer counts, so the organisation can be onboarded again as a new participant (OB-R06), and the old participant and its records stay as they are. A participant in any other status still blocks the name. Names are compared by the existing rule of createParticipant. This is an assumed answer, not an answer of the IAA owners; it is to be checked with them before go-live.

Acceptance criteria: to be written in step 4.
