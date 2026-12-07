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

## Acceptance criteria

**AC1 (main)**  
Traces to: OB-R07, BP-OB.05, AD-04, AD-05, AD-23, offboardParticipant, decision 8  
**Given** participant P is ACTIVE, every applicable check passes, P holds three VALID credentials and Onboarding has recorded one Tier 1 user id U1 for P  
**And** the Identity Provider revokes the first credential, answers 503 to the revocation of the second, and revokes the third  
**When** I invoke POST /v1/participants/{participantId}/offboardings for P  
**Then** the Offboarding service sends a revocation for all three credentials, the third included  
**And** I receive a 201 Created response with result INTERRUPTED and participant.status OFFBOARDING  
**And** revokedCredentials is 2, failedRevocations is 1, disabledAccounts is 0, disabledUserIds is empty and failedAccounts is 0  
**And** no call is made to Onboarding or to updateUserById, U1 stays enabled, and no PUT with status OFFBOARDED is sent  
**And** notification is NOT_APPLICABLE  
**And** the Identity Provider shows P with status OFFBOARDING and the second credential with status SUSPENDED

**AC2 (main)**  
Traces to: OB-R07, AD-04, I5, I6, offboardParticipant  
**Given** participant P has status OFFBOARDING after an interrupted attempt, with two credentials still SUSPENDED  
**When** I invoke POST /v1/participants/{participantId}/offboardings for P  
**Then** no Contract Manager and not the Catalogue is called  
**And** only the two credentials still VALID or SUSPENDED are revoked  
**And** I receive a 201 Created response with result COMPLETED, participant.status OFFBOARDED, an empty checks list, revokedCredentials 2 and failedRevocations 0

**AC3 (main)**  
Traces to: OB-R05, OB-R07, AD-04, updateParticipantStatus  
**Given** participant P has status OFFBOARDING and every credential of P is already REVOKED or EXPIRED  
**When** I invoke POST /v1/participants/{participantId}/offboardings for P  
**Then** no revocation is sent  
**And** P is set to OFFBOARDED and I receive result COMPLETED with revokedCredentials 0

**AC4 (main)**  
Traces to: OB-R07, AD-03, AD-04, updateParticipantStatus, C9, M5  
**Given** participant P has status OFFBOARDING and every credential has been revoked in this attempt  
**And** the Identity Provider answers 503 to PUT /tier1/v2/participants/{participantId}/status with OFFBOARDED, or an unexpected error occurs in the Offboarding service after P was set to OFFBOARDING  
**When** the Offboarding service finishes the attempt  
**Then** I receive a 201 Created response with result INTERRUPTED and participant.status OFFBOARDING, not a 500  
**And** the attempt is recorded

**AC5 (main)**  
Traces to: OB-R07, AD-04, AD-06, m30  
**Given** a component test with a stubbed Identity Provider that refuses OFFBOARDED with 409 invalidState because a credential of P is still VALID or SUSPENDED, although every revocation of the attempt succeeded  
**When** the Offboarding service finishes the attempt  
**Then** I receive result INTERRUPTED and participant.status OFFBOARDING  
**And** a repeated off-boarding can still complete

**AC6 (corner)**  
Traces to: AD-04, I6, m30, A25  
**Given** a credential of P was revoked by someone else after the Offboarding service listed it  
**When** the Offboarding service reads the status of that credential just before its revocation and finds it REVOKED  
**Then** it sends no revocation for it, and this does not make the attempt INTERRUPTED  
**And** that credential is counted neither in revokedCredentials nor in failedRevocations

**AC7 (corner)**  
Traces to: OB-R13, AD-12  
**Given** attempt A1 for participant P ended INTERRUPTED and operator O2 (another user with role IATTR_M) repeats the off-boarding  
**When** the repeat ends  
**Then** a new attempt A2 is recorded with its own id and requestedBy O2  
**And** reading A1 still gives result INTERRUPTED and its original values

**AC8 (main)**  
Traces to: OB-R05, OB-R07, Q5, AD-23, I6, decisions 4 and 8  
**Given** participant P is ACTIVE, every applicable check passes and P holds two VALID credentials  
**And** the Identity Provider suspends both credentials and answers 503 to every revocation  
**When** I invoke POST /v1/participants/{participantId}/offboardings for P  
**Then** I receive a 201 Created response with result INTERRUPTED, participant.status OFFBOARDING, revokedCredentials 0 and failedRevocations 2  
**And** both credentials have status SUSPENDED, so P cannot use them while it waits for the repeat  
**And** a request to reactivate either credential is refused with 409 invalidState (OFFB-15)

**AC9 (corner)**  
Traces to: AD-04, AD-23, A25  
**Given** participant P has status OFFBOARDING and one credential of P is still VALID, because its suspension failed in an earlier attempt  
**When** I invoke POST /v1/participants/{participantId}/offboardings for P  
**Then** the Offboarding service sets that credential to SUSPENDED before it sends its revocation  
**And** it reads the status of that credential just before the revocation, finds it not REVOKED, and counts it after the revocation answered 200 (A25)  
**And** I receive result COMPLETED with revokedCredentials 1

**AC10 (corner)**  
Traces to: OB-R05, AD-05, I5, M3  
**Given** participant P passes its checks and holds 150 VALID credentials  
**When** I invoke POST /v1/participants/{participantId}/offboardings for P  
**Then** the Offboarding service reads the credential list with status VALID in pages of 100 until a page comes back short, and then the list with status SUSPENDED  
**And** all 150 credentials are suspended and then revoked, revokedCredentials is 150 and the result is COMPLETED

**AC11 (main)**  
Traces to: OB-R07, OB-R12, OB-R13, AD-24, offboardParticipant, M5, V2  
**Given** the Offboarding service set participant P to OFFBOARDED and then stopped before it wrote the end entry of the attempt  
**When** the lock of that attempt has expired and the recovery job runs  
**Then** the job reads the status of P back (OFFBOARDED) and writes the end entry with result COMPLETED and recovered true, with the counts 0  
**And** the e-mail outbox entry is released, so exactly one EmailNotification is published for P  
**And** when the status read back is OFFBOARDING instead, the end entry has result INTERRUPTED, recovered true, and no EmailNotification is published

**AC12 (corner)**  
Traces to: OB-R02, OB-R07, AD-04, offboardParticipant, M5, m22, V2  
**Given** participant P has status OFFBOARDING, but the store holds no attempt of P whose checks passed and no confirmed forced request for P (the status was set another way)  
**And** the Contract Manager of agent agent-a.example of P reports 1 agreement  
**When** I invoke POST /v1/participants/{participantId}/offboardings for P  
**Then** the checks run, the attempt shows ACTIVE_CONTRACTS with outcome FAILED and result STOPPED  
**And** no credential or account of P is touched and P stays OFFBOARDING

**AC13 (corner)**  
Traces to: OB-R07, AD-03, I5, I6, offboardParticipant, C9, m4, m31  
**Given** participant P passes its checks and is set to OFFBOARDING, and then the Identity Provider answers 401 or 403 to the revocation calls (for example because the exchanged token was refused)  
**When** the attempt ends  
**Then** I receive a 201 Created response with result INTERRUPTED and participant.status OFFBOARDING, and failedRevocations counts the refused revocations  
**And** when the same refusal comes before the Offboarding mark (on the read of P), I receive 503 dependencyUnavailable and nothing changes
