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

Note (validation, decisions 2 and 4): right after the participant is marked Offboarding, its Valid credentials are suspended in one step, before the first revocation (AD-23). The Tier 1 accounts are disabled with the Offboarding service's own token (scope user:disable), not with the operator's token (AD-21); the revocation keeps the operator's token.

Traces to: OB-R01, OB-R05, OB-R06, BP-OB.01, BP-OB.05, AD-01, AD-03, AD-05, AD-10, AD-12, AD-21, AD-23, I1, I3, I4, I5, I6, offboardParticipant, getParticipant, updateParticipantStatus

Acceptance Criteria:

**AC1** (main)
Traces to: OB-R01, OB-R05, BP-OB.01, BP-OB.05, AD-03, AD-10, AD-21, offboardParticipant, C10, C12, decisions 1 and 8
# GIVEN I am an authenticated user with role IATTR_M\
**And** participant P exists with status ACTIVE, isAuthority false, participantRoles PROVIDER and CONSUMER, and applicantEmail legal@acme.example\
**And** the Contract Manager on every agent of P reports 0 agreements and 0 negotiations\
**And** the Catalogue reports 0 active resource descriptions for P\
**And** P holds two credentials with status VALID and one with status SUSPENDED\
**And** Onboarding has recorded one Tier 1 user id U1 for P, and U1 is enabled in Users and Roles\
**When** I invoke POST /v1/participants/{participantId}/offboardings for P\
**Then** I receive a 201 Created response with an Offboarding body\
**And** result is COMPLETED, participant.id is P and participant.status is OFFBOARDED\
**And** checks holds ACTIVE_CONTRACTS with outcome PASSED and ACTIVE_RESOURCE_DESCRIPTIONS with outcome PASSED, both without activeCount\
**And** revokedCredentials is 3, failedRevocations is 0, disabledAccounts is 1, disabledUserIds is [U1], failedAccounts is 0 and notification is QUEUED

**AC2** (main)
Traces to: OB-R05, OB-R15, AD-02, getParticipant
# GIVEN the off-boarding of participant P has answered 201 with result COMPLETED\
**When** the participant P is read through GET /tier1/v2/participants/{participantId}\
**Then** I receive a 200 OK response with status OFFBOARDED\
**And** every credential of P that was VALID or SUSPENDED before the attempt has status REVOKED

**AC3** (main)
Traces to: OB-R05, OB-R07, AD-03, AD-23, I4, I6, updateParticipantStatus, decision 4
# GIVEN participant P is ACTIVE, every applicable check passes, and P holds two VALID credentials and one SUSPENDED credential\
**When** the Offboarding service runs the off-boarding of P\
**Then** it calls PUT /tier1/v2/participants/{participantId}/status with status OFFBOARDING and receives 200 before it changes any credential\
**And** right after that it sends PATCH /tier1/v2/credentials/{credentialId} with SUSPENDED for each of the two VALID credentials, before it sends the first PATCH with REVOKED\
**And** it calls PUT /tier1/v2/participants/{participantId}/status with status OFFBOARDED only after all three revocations and the account step have succeeded

**AC4** (main)
Traces to: OB-R06, AD-05, A15
# GIVEN participant P has been offboarded with result COMPLETED\
**When** an agent of P calls the governance authority's Tier 2 gateway with the certificate of its revoked credential\
**Then** the gateway refuses the call because the OCSP check reports the certificate as revoked

**AC5** (corner)
Traces to: OB-R05, AD-05, I5, I6
# GIVEN participant P is ACTIVE, every applicable check passes, and P holds one credential with status EXPIRED and one with status REVOKED besides one VALID credential\
**When** I invoke POST /v1/participants/{participantId}/offboardings for P\
**Then** the Offboarding service sends a revocation for the VALID credential only\
**And** the EXPIRED and REVOKED credentials keep their status\
**And** revokedCredentials is 1

**AC6** (corner)
Traces to: OB-R05, AD-05, offboardParticipant
# GIVEN participant P is ACTIVE, every applicable check passes, and P holds no credential with status VALID or SUSPENDED\
**When** I invoke POST /v1/participants/{participantId}/offboardings for P\
**Then** I receive a 201 Created response with result COMPLETED and revokedCredentials 0\
**And** no revocation is sent\
**And** P has status OFFBOARDED

**AC7** (corner)
Traces to: A12, AD-11, AD-21, I4, I5, I6, I13, I14, decision 2
# GIVEN I am an authenticated user with role IATTR_M, without role T1UAR_M, and participant P is ACTIVE with every applicable check passing\
**When** I invoke POST /v1/participants/{participantId}/offboardings for P\
**Then** the calls that list, suspend and revoke the credentials of P (I5, I6) carry my bearer token\
**And** the calls that disable its Tier 1 accounts (updateUserById, I13) carry the Offboarding service's own token with scope user:disable and pass my user id for the record, not my token\
**And** the read of its recorded Tier 1 user ids (I14) carries a service token with scope tier1Users:read\
**And** the status changes (I4) carry a service token with scope participant:offboard and not my token\
**And** the attempt completes although I do not hold T1UAR_M

**AC8** (corner)
Traces to: AD-10, OB-R13, offboardParticipant, getOffboarding
# GIVEN I have received a 201 Created response to POST /v1/participants/{participantId}/offboardings\
**When** I read the Location header\
**Then** it holds the URL /v1/participants/{participantId}/offboardings/{offboardingId} where offboardingId is the id in the body\
**And** a GET on that URL answers 200 with the same id, participant, result, checks and revokedCredentials
