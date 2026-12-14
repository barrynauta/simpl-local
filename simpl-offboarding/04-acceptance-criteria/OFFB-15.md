# OFFB-15: [API] Identity Provider refuses new credentials for a participant that is not Active
- Status: Draft
- Type: Story
- Created: 2026-12-04
- Source: step 3 of the simpl-offboarding experiment (03-user-stories)

## Description and acceptance criteria

**As a**

Governance Authority Representative with role IATTR_M

**I want** to

have the Identity Provider answer 409 invalidState to every way of giving a participant that is not ACTIVE a new or renewed credential: creating a credential, accepting a CSR, manual renewal, automatic renewal and reactivating a suspended credential, while revoking stays allowed in every status

**So that**

no new credential is issued from the moment the off-boarding marks the participant, and an offboarded participant can never obtain one again.

Note: The step 2 changes file now lists every operation concerned (added after S6): createCredential, updateParticipantCSR, updateCredential (reactivation and renewal), createParticipantAutomaticRenewal and updateParticipantAutomaticRenewal.

Traces to: OB-R06, OB-R07, BP-OB.05, AD-06, I7, createCredential, updateParticipantCSR, updateCredential, createParticipantAutomaticRenewal, updateParticipantAutomaticRenewal

Acceptance Criteria:

**AC1** (main)
Traces to: OB-R06, OB-R07, AD-06, createCredential
# GIVEN participant P has status OFFBOARDING or OFFBOARDED\
**When** a caller allowed to create credentials (IATTR_M or APPLICANT) invokes POST /tier1/v2/participants/{participantId}/credentials for P\
**Then** the caller receives a 409 Conflict response with problem type urn:problem-type:simpl:identityProvider:invalidState\
**And** no credential is created for P

**AC2** (main)
Traces to: OB-R06, OB-R07, AD-06, updateParticipantCSR
# GIVEN participant P has status OFFBOARDING or OFFBOARDED\
**When** a CSR with a valid dNSName is uploaded through PUT /tier1/v2/participants/{participantId}/csr for P\
**Then** the answer is 409 Conflict with problem type urn:problem-type:simpl:identityProvider:invalidState\
**And** no CSR is accepted and no agent is recorded

**AC3** (main)
Traces to: OB-R06, AD-06, updateCredential
# GIVEN participant P has status OFFBOARDING or OFFBOARDED and holds a SUSPENDED credential C\
**When** PATCH /tier1/v2/credentials/{credentialId} for C asks status VALID\
**Then** the answer is 409 Conflict with problem type urn:problem-type:simpl:identityProvider:invalidState\
**And** C stays SUSPENDED

**AC4** (main)
Traces to: OB-R06, AD-06, updateCredential
# GIVEN participant P has status OFFBOARDING or OFFBOARDED and holds a credential C\
**When** a manual renewal of C is requested through PATCH /tier1/v2/credentials/{credentialId}\
**Then** the answer is 409 Conflict with problem type urn:problem-type:simpl:identityProvider:invalidState\
**And** no new or renewed credential is issued

**AC5** (main)
Traces to: OB-R06, AD-06, createParticipantAutomaticRenewal, updateParticipantAutomaticRenewal
# GIVEN participant P has status OFFBOARDING or OFFBOARDED\
**When** POST or PUT /tier1/v2/participants/{participantId}/automaticRenewal is invoked for P\
**Then** the answer is 409 Conflict with problem type urn:problem-type:simpl:identityProvider:invalidState\
**And** the automatic renewal settings of P do not change

**AC6** (main)
Traces to: OB-R06, OB-R07, AD-06
# GIVEN participant P has an automatic renewal configured and a credential that reaches its renewal moment while P has status OFFBOARDING or OFFBOARDED\
**When** the automatic renewal would run\
**Then** no renewed credential is issued for P

**AC7** (main)
Traces to: OB-R05, AD-05, AD-06, updateCredential
# GIVEN participant P has status OFFBOARDING or OFFBOARDED and holds a VALID or SUSPENDED credential C\
**When** PATCH /tier1/v2/credentials/{credentialId} for C asks status REVOKED\
**Then** the answer is not 409\
**And** C is REVOKED

**AC8** (corner)
Traces to: AD-06, createCredential, updateParticipantCSR, updateCredential
# GIVEN participant P has status ACTIVE\
**When** a credential is created, a CSR is uploaded, a credential is renewed or reactivated, or an automatic renewal is set for P as published\
**Then** none of these is refused with 409 invalidState

**AC9** (corner)
Traces to: AD-06, AD-19, D5, updateParticipantCSR
# GIVEN participant P has status OFFBOARDED\
**When** a CSR without a subjectAltName of type dNSName is uploaded for P\
**Then** the answer is 400 Bad Request with problem type urn:problem-type:simpl:identityProvider:invalidInput, because 400 comes before 409 in the D5 order
