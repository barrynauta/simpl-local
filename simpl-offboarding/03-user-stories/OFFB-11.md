# OFFB-11: [API] Every off-boarding attempt is recorded and can be read back
- Status: Draft
- Type: Story
- Created: 2026-12-04
- Source: step 3 of the simpl-offboarding experiment (03-user-stories)

## Description and acceptance criteria

**As a** Governance Authority Representative (role IATTR_M),  
**I want** every off-boarding attempt to be recorded and readable afterwards,  
**so that** the governance authority can always show who off-boarded whom, when, and why an attempt stopped.

Traces to: OB-R13, BP-OB.01, BP-OB.02, BP-OB.03, BP-OB.04, BP-OB.05, AD-10, AD-12, I1, I2, offboardParticipant, getOffboarding

### How

Have every attempt that ran recorded once, append only, with who (user id from the token), when (requested and finished), which participant, the result, the outcome of each check and how many credentials were revoked, plus a structured log line with a correlation id for every call including refused ones, and read a recorded attempt back via API (GET /v1/participants/{participantId}/offboardings/{offboardingId})

### Notes

- Refused calls (401, 403, 404, 409) go to the log only, as answered in A19; step 2 now says the same everywhere (S5).
- *Step 4, C10, C18, C25:* the record also holds how many Tier 1 accounts were disabled (disabledAccounts); refused calls answered 400 or 406 go to the log only as well; reading an attempt under the id of another participant answers 404.
- *Validation, decisions 1, 3 and 8:* the attempt also holds failedRevocations, disabledUserIds, failedAccounts and, for a forced attempt, forcedRequest (requester, confirmer, reason); the result can also be FORCED.
- *Validation round 2, M5, m24, m27, m28:* the attempt also holds the operator's mandatory reason (V1 proposed) and, when the recovery job closed it, recovered true. It is kept as a start entry and an end entry that are never changed (AD-24, V2 proposed); an attempt still running is not returned (404). The structured log line carries the full record, and the database role of the service cannot update or delete entries (m27). Attempt records follow the configured audit retention; once an e-mail is SENT, its recipient and body are deleted from the outbox entry (m24).
- *Factory run 1, A26, A38, A39, 5 Dec 2026:* the structured log line carries the record as a nested JSON object under the member offboarding, every member of the record its own field, never a serialised string (A26, AC15). When the store is lost after changes were made, the answer is 503, not 201, and the recovery job writes the record later as recovered (A38, AC18). A second attempt that reaches the end after the first outlived its lock ends INTERRUPTED with the reason "another attempt completed first" in its record (A39; how the answer shows it is A42).

Acceptance criteria: to be written in step 4.
