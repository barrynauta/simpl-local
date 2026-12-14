# OFFB-9: [API] An interrupted off-boarding can be repeated until the participant is Offboarded
- Status: Draft
- Type: Story
- Created: 2026-12-04
- Source: step 3 of the simpl-offboarding experiment (03-user-stories)

## Description and acceptance criteria

**As a**

Governance Authority Representative with role IATTR_M

**I want** to

receive 201 with result INTERRUPTED and participant status OFFBOARDING when not every credential could be revoked, and, when I repeat the off-boarding of a participant in Offboarding, have the Offboarding service skip the checks, revoke only the credentials still Valid or Suspended and set Offboarded; every step is idempotent

**So that**

a participant in Offboarding can always reach Offboarded, and Offboarding is never left as a final state.

Note (step 4, C9): after the participant is set to Offboarding, every error, an unexpected one included, ends the attempt as INTERRUPTED and is recorded. OFFBOARDED is set only after the attempt record and the e-mail outbox entry can be written; when they cannot, the answer is 503 and the participant stays in Offboarding, so the repeat finishes the job.

Traces to: OB-R05, OB-R07, BP-OB.05, AD-04, AD-05, I1, I4, I5, I6, offboardParticipant, updateParticipantStatus

Acceptance Criteria:

**AC1** (main)
Traces to: OB-R07, BP-OB.05, AD-04, AD-05, offboardParticipant
# GIVEN participant P is ACTIVE, every applicable check passes and P holds three VALID credentials\
**And** the Identity Provider revokes the first credential and answers 503 to the revocation of the second\
**When** I invoke POST /v1/participants/{participantId}/offboardings for P\
**Then** I receive a 201 Created response with result INTERRUPTED and participant.status OFFBOARDING\
**And** revokedCredentials equals the number of credentials this attempt revoked\
**And** notification is NOT_APPLICABLE\
**And** the Identity Provider shows P with status OFFBOARDING

**AC2** (main)
Traces to: OB-R07, AD-04, I5, I6, offboardParticipant
# GIVEN participant P has status OFFBOARDING after an interrupted attempt, with two credentials still VALID\
**When** I invoke POST /v1/participants/{participantId}/offboardings for P\
**Then** no Contract Manager and not the Catalogue is called\
**And** only the two credentials still VALID or SUSPENDED are revoked\
**And** I receive a 201 Created response with result COMPLETED, participant.status OFFBOARDED, an empty checks list and revokedCredentials 2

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
