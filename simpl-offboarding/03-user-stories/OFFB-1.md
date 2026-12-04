# OFFB-1: [API] Governance Authority off-boards a participant whose checks all pass
- Status: Draft
- Type: Story
- Created: 2026-12-04
- Source: step 3 of the simpl-offboarding experiment (03-user-stories)

## Description and acceptance criteria

**As a**

Governance Authority Representative with role IATTR_M

**I want** to

via API (POST /v1/participants/{participantId}/offboardings), off-board an Active participant whose applicable checks all pass, so that the Offboarding service marks it Offboarding, revokes each of its Valid and Suspended Tier 2 credentials through the Identity Provider's existing revoke operation with my token, sets it to Offboarded and answers 201 with result COMPLETED

**So that**

the participant is removed from the data space for good in one automated flow, without manual steps in between.

Note: The revocation calls (I5, I6) carry the operator's token (A12); the status change (I4) uses the service token with scope participant:offboard.

Traces to: OB-R01, OB-R05, OB-R06, BP-OB.01, BP-OB.05, AD-01, AD-03, AD-05, AD-10, AD-12, I1, I3, I4, I5, I6, offboardParticipant, getParticipant, updateParticipantStatus

Acceptance criteria: to be written in step 4.
