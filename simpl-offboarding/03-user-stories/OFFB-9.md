# OFFB-9: [API] An interrupted off-boarding can be repeated until the participant is Offboarded
- Status: Draft
- Type: Story
- Created: 2026-12-04
- Source: step 3 of the simpl-offboarding experiment (03-user-stories)

## Description and acceptance criteria

**As a** Governance Authority Representative (role IATTR_M),  
**I want** to repeat an off-boarding that was interrupted halfway, until the participant is Offboarded,  
**so that** a participant is never left stuck in Offboarding.

Traces to: OB-R05, OB-R07, BP-OB.05, AD-04, AD-05, AD-23, I1, I4, I5, I6, offboardParticipant, updateParticipantStatus

### How

Receive 201 with result INTERRUPTED and participant status OFFBOARDING, with the exact number of credentials revoked and not revoked, when not every credential could be suspended or revoked, not every recorded Tier 1 account could be disabled, or any other error came after the Offboarding mark (every credential is tried, and after a failed revocation the Tier 1 accounts and Offboarded are skipped), and, when I repeat the off-boarding of a participant in Offboarding whose checks passed in a recorded attempt, have the Offboarding service skip the checks, revoke only the credentials still Valid or Suspended and set Offboarded; every step is idempotent.

### Notes

- *Step 4, C9:* after the participant is set to Offboarding, every error, an unexpected one included, ends the attempt as INTERRUPTED and is recorded. OFFBOARDED is set only after the attempt record and the e-mail outbox entry can be written; when they cannot, the answer is 503 and the participant stays in Offboarding, so the repeat finishes the job.
- *Validation, decisions 4 and 8:* right after the Offboarding mark every Valid credential is suspended, so a participant left in Offboarding cannot act while it waits for the repeat (AD-23). Every credential is tried, also after a failure; when any revocation failed, the account step and OFFBOARDED are skipped and the attempt records revokedCredentials and failedRevocations exactly. A repeat first suspends what is still Valid.
- *Validation round 2, M3, M5, m12, m22:* the story text above was reworded to cover the Tier 1 accounts (S1, U12) and every error after the mark (C9). C9 is refined by M5: a start entry is written before the Offboarding mark, so after the mark no 503 is given, except the two cases of A38 (factory run 1): the read-back after a failed mark also fails, or the store is lost after changes were made; if the service stops before the end entry, a recovery job closes the attempt from the status read back, marked recovered (AD-24, V2 proposed). A repeat skips the checks only when the store holds a recorded attempt of this participant whose checks passed, or a confirmed forced request; otherwise the checks run (m22). The credential list is read per status with pageSize 100 until a page comes back short (M3).
- *Factory run 1, A25, 5 Dec 2026:* the status of each credential is read just before its revocation. One found REVOKED is skipped and counted neither as revoked nor as failed (AC6). A credential counts in revokedCredentials only when it was read as not revoked and the revocation answered 200. A revocation by someone else between the read and the revocation can make the count one too high (step 2 §9).

Acceptance criteria: to be written in step 4.
