# OFFB-9: [API] An interrupted off-boarding can be repeated until the participant is Offboarded
- Status: Draft
- Type: Story
- Created: 2026-12-04
- Source: step 3 of the simpl-offboarding experiment (03-user-stories)

## Description and acceptance criteria

**As a**

Governance Authority Representative with role IATTR_M

**I want** to

receive 201 with result INTERRUPTED and participant status OFFBOARDING, with the exact number of credentials revoked and not revoked, when not every credential could be revoked (every credential is tried, and the Tier 1 accounts and Offboarded are then skipped), and, when I repeat the off-boarding of a participant in Offboarding, have the Offboarding service skip the checks, revoke only the credentials still Valid or Suspended and set Offboarded; every step is idempotent

**So that**

a participant in Offboarding can always reach Offboarded, and Offboarding is never left as a final state.

Note (step 4, C9): after the participant is set to Offboarding, every error, an unexpected one included, ends the attempt as INTERRUPTED and is recorded. OFFBOARDED is set only after the attempt record and the e-mail outbox entry can be written; when they cannot, the answer is 503 and the participant stays in Offboarding, so the repeat finishes the job.

Note (validation, decisions 4 and 8): right after the Offboarding mark every Valid credential is suspended, so a participant left in Offboarding cannot act while it waits for the repeat (AD-23). Every credential is tried, also after a failure; when any revocation failed, the account step and OFFBOARDED are skipped and the attempt records revokedCredentials and failedRevocations exactly. A repeat first suspends what is still Valid.

Traces to: OB-R05, OB-R07, BP-OB.05, AD-04, AD-05, AD-23, I1, I4, I5, I6, offboardParticipant, updateParticipantStatus

Acceptance criteria: to be written in step 4.
