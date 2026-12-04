# OFFB-21: [API] Catalogue counts the active resource descriptions of a participant
- Status: Draft
- Type: Story
- Created: 2026-12-04
- Source: step 3 of the simpl-offboarding experiment (03-user-stories)

## Description and acceptance criteria

**As**

the Offboarding service

**I want** to

via a service-to-service API (GET /v1/participants/{participantId}/activeResourceDescriptionSummary, scope resourceDescription:read), get the number of self-descriptions whose issuer is the participant and whose status is active or deprecated (revoked and eol do not count), with the Identity Provider id translated to the catalogue's issuer id; a participant without descriptions gets 0, not 404

**So that**

I can verify that a provider has no published resource description left before it is off-boarded.

Note (step 4, C21): a participant whose id cannot be translated to an issuer id (no credential subject, never held a credential) gets 0. Descriptions submitted and waiting for approval are not counted, because they are not published; OFFB-22 stops them from being approved afterwards.

Note (validation, decision 9, reverses the first half of C21): a participant whose id cannot be translated to an issuer id answers 409 invalidState, never 0. Whether to count by issuer or by the participant id claim in the description is open with the catalogue owners (O3).

Traces to: OB-R03, OB-R09, BP-OB.03, AD-08, I8, getActiveResourceDescriptionSummary

Acceptance criteria: to be written in step 4.
