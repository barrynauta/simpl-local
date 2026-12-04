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

Acceptance Criteria:

**AC1** (main)
Traces to: OB-R07, BP-OB.05, AD-04, AD-05, AD-23, offboardParticipant, decision 8
# GIVEN participant P is ACTIVE, every applicable check passes, P holds three VALID credentials and Onboarding has recorded one Tier 1 user id U1 for P\
**And** the Identity Provider revokes the first credential, answers 503 to the revocation of the second, and revokes the third\
**When** I invoke POST /v1/participants/{participantId}/offboardings for P\
**Then** the Offboarding service sends a revocation for all three credentials, the third included\
**And** I receive a 201 Created response with result INTERRUPTED and participant.status OFFBOARDING\
**And** revokedCredentials is 2, failedRevocations is 1, disabledAccounts is 0, disabledUserIds is empty and failedAccounts is 0\
**And** no call is made to Onboarding or to updateUserById, U1 stays enabled, and no PUT with status OFFBOARDED is sent\
**And** notification is NOT_APPLICABLE\
**And** the Identity Provider shows P with status OFFBOARDING and the second credential with status SUSPENDED

**AC2** (main)
Traces to: OB-R07, AD-04, I5, I6, offboardParticipant
# GIVEN participant P has status OFFBOARDING after an interrupted attempt, with two credentials still SUSPENDED\
**When** I invoke POST /v1/participants/{participantId}/offboardings for P\
**Then** no Contract Manager and not the Catalogue is called\
**And** only the two credentials still VALID or SUSPENDED are revoked\
**And** I receive a 201 Created response with result COMPLETED, participant.status OFFBOARDED, an empty checks list, revokedCredentials 2 and failedRevocations 0

**AC3** (main)
Traces to: OB-R05, OB-R07, AD-04, updateParticipantStatus
# GIVEN participant P has status OFFBOARDING and every credential of P is already REVOKED or EXPIRED\
**When** I invoke POST /v1/participants/{participantId}/offboardings for P\
**Then** no revocation is sent\
**And** P is set to OFFBOARDED and I receive result COMPLETED with revokedCredentials 0

**AC4** (corner)
Traces to: OB-R07, AD-03, AD-04, updateParticipantStatus, C9
# GIVEN participant P has status OFFBOARDING and every credential has been revoked in this attempt\
**And** the Identity Provider answers 503 to PUT /tier1/v2/participants/{participantId}/status with OFFBOARDED, or an unexpected error occurs in the Offboarding service after P was set to OFFBOARDING\
**When** the Offboarding service finishes the attempt\
**Then** I receive a 201 Created response with result INTERRUPTED and participant.status OFFBOARDING, not a 500\
**And** the attempt is recorded

**AC5** (corner)
Traces to: OB-R07, AD-04, AD-06
# GIVEN the Identity Provider refuses OFFBOARDED with 409 invalidState because a credential of P is still VALID or SUSPENDED\
**When** the Offboarding service finishes the attempt\
**Then** I receive result INTERRUPTED and participant.status OFFBOARDING\
**And** a repeated off-boarding can still complete

**AC6** (corner)
Traces to: AD-04
# GIVEN a credential of P was revoked by someone else after the Offboarding service listed it, so the Identity Provider reports it as already revoked\
**When** the Offboarding service revokes it\
**Then** this does not make the attempt INTERRUPTED

**AC7** (corner)
Traces to: OB-R13, AD-12
# GIVEN attempt A1 for participant P ended INTERRUPTED and operator O2 (another user with role IATTR_M) repeats the off-boarding\
**When** the repeat ends\
**Then** a new attempt A2 is recorded with its own id and requestedBy O2\
**And** reading A1 still gives result INTERRUPTED and its original values

**AC8** (main)
Traces to: OB-R05, OB-R07, Q5, AD-23, I6, decisions 4 and 8
# GIVEN participant P is ACTIVE, every applicable check passes and P holds two VALID credentials\
**And** the Identity Provider suspends both credentials and answers 503 to every revocation\
**When** I invoke POST /v1/participants/{participantId}/offboardings for P\
**Then** I receive a 201 Created response with result INTERRUPTED, participant.status OFFBOARDING, revokedCredentials 0 and failedRevocations 2\
**And** both credentials have status SUSPENDED, so P cannot use them while it waits for the repeat\
**And** a request to reactivate either credential is refused with 409 invalidState (OFFB-15)

**AC9** (corner)
Traces to: AD-04, AD-23
# GIVEN participant P has status OFFBOARDING and one credential of P is still VALID, because its suspension failed in an earlier attempt\
**When** I invoke POST /v1/participants/{participantId}/offboardings for P\
**Then** the Offboarding service sets that credential to SUSPENDED before it sends its revocation\
**And** I receive result COMPLETED with revokedCredentials 1
