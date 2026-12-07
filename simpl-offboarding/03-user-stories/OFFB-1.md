# OFFB-1: [API] Governance Authority off-boards a participant whose checks all pass
- Status: Draft
- Type: Story
- Created: 2026-12-04
- Source: step 3 of the simpl-offboarding experiment (03-user-stories)

## Description and acceptance criteria

**As a** Governance Authority Representative (role IATTR_M),  
**I want** to off-board a participant whose checks all pass, in one step,  
**so that** the participant is removed from the data space for good, with no manual steps in between.

Traces to: OB-R01, OB-R05, OB-R06, BP-OB.01, BP-OB.05, AD-01, AD-03, AD-05, AD-10, AD-12, AD-21, AD-23, I1, I3, I4, I5, I6, offboardParticipant, getParticipant, updateParticipantStatus

### How

Via API (POST /v1/participants/{participantId}/offboardings), off-board an Active participant whose applicable checks all pass, so that the Offboarding service marks it Offboarding, revokes each of its Valid and Suspended Tier 2 credentials through the Identity Provider's existing revoke operation with me as the subject, sets it to Offboarded and answers 201 with result COMPLETED.

### Notes

- The revocation calls (I5, I6) carry the operator's token (A12); the status change (I4) uses the service token with scope participant:offboard.
- *Validation, decisions 2 and 4:* right after the participant is marked Offboarding, its Valid credentials are suspended in one step, before the first revocation (AD-23). The Tier 1 accounts are disabled with the Offboarding service's own token (scope user:disable), not with the operator's token (AD-21); the revocation keeps the operator's token.
- *Validation round 2, M1, M3, M5, m4, m28:* the request carries my mandatory reason, which the attempt keeps (V1 proposed). The credential list is read per status (VALID, then SUSPENDED) with pageSize 100 until a page comes back short, and every suspension and revocation sends the reason the published body requires (M3). A start entry is written before the Offboarding mark (AD-24). The Tier 1 accounts are read and written back whole with enabled false (M1). The revocation calls carry a token exchanged from mine, with me as the subject and the Identity Provider as audience; my own token is not forwarded (m4, O6, assumed 5 Dec 2026).

Acceptance criteria: to be written in step 4.
