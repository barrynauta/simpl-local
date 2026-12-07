# OFFB-21: [API] Catalogue counts the active resource descriptions of a participant
- Status: Deferred (ADR-002, proposed 7 Dec 2026)
- Type: Story
- Created: 2026-12-04
- Source: step 3 of the simpl-offboarding experiment (03-user-stories)

## Description and acceptance criteria

**As** the Offboarding service,  
**I want** the Catalogue to tell me how many active resource descriptions a participant has,  
**so that** I can verify that a provider has no published offer left before it is off-boarded.

Traces to: OB-R03, OB-R09, BP-OB.03, AD-08, I8, getActiveResourceDescriptionSummary

### How

Via a service-to-service API (GET /v1/participants/{participantId}/activeResourceDescriptionSummary, scope resourceDescription:read), get the number of self-descriptions whose issuer is the participant and whose status is active or deprecated (revoked and eol do not count), with the Identity Provider id translated to the catalogue's issuer id; a participant without descriptions gets 0, not 404.

### Notes

- *Step 4, C21:* a participant whose id cannot be translated to an issuer id (no credential subject, never held a credential) gets 0. Descriptions submitted and waiting for approval are not counted, because they are not published; OFFB-22 stops them from being approved afterwards.
- *Validation, decision 9, reverses the first half of C21:* a participant whose id cannot be translated to an issuer id answers 409 invalidState, never 0. Whether to count by issuer or by the participant id claim in the description is open with the catalogue owners (O3).
- *ADR-002, proposed 7 Dec 2026:* deferred. Off-boarding moves into the participant life cycle of the Identity Provider and the Governance Authority does the pre-checks by hand, as requested in May 2026; this story comes back only with option C of ADR-002 (an event-fed read model). Its criteria are kept and retired by ADR-002.

Acceptance criteria: to be written in step 4.
