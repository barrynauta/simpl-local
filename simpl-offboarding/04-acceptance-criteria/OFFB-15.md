# OFFB-15: [API] Identity Provider refuses new credentials for a participant that is not Active
- Status: Draft
- Type: Story
- Created: 2026-12-04
- Source: step 3 of the simpl-offboarding experiment (03-user-stories)

## Description and acceptance criteria

**As a** Governance Authority Representative (role IATTR_M),  
**I want** the Identity Provider to refuse any new or renewed credential for a participant that is not Active,  
**so that** no new credential is issued once the off-boarding has started, and an offboarded participant can never get one again.

Traces to: OB-R06, OB-R07, BP-OB.05, AD-06, I7, createCredential, updateParticipantCSR, updateCredential, createParticipantAutomaticRenewal, updateParticipantAutomaticRenewal, storeCSRFromParticipant, requestCredentialsRenewalForParticipant, updateCredentialFromParticipant

### How

Have the Identity Provider answer 409 invalidState to every way of giving a participant that is not ACTIVE a new or renewed credential: creating a credential, accepting a CSR, manual renewal, automatic renewal and reactivating a suspended credential, on Tier 1 and on the Tier 2 operations the participant's own agent uses (storing a CSR, requesting a renewal, setting the credential in use), while suspending and revoking stay allowed in every status.

### Notes

- The step 2 changes file now lists every operation concerned (added after S6): createCredential, updateParticipantCSR, updateCredential (reactivation and renewal), createParticipantAutomaticRenewal and updateParticipantAutomaticRenewal.
- *Validation round 2, M3, M4, m19:* updateCredential renews nothing (its body has only status and reason, and reason is required): the manual renewal behind the Renew action is createCredential for a participant with a renewal request, and participants ask for CSRs and renewals over Tier 2 (storeCSRFromParticipant, requestCredentialsRenewalForParticipant, updateCredentialFromParticipant), which now answer 409 as well (identityprovider-tier2-v2-offboarding-changes.yaml). The status change and every issuing operation take the same lock on the participant record, so no credential is issued after OFFBOARDING is set.

## Acceptance criteria

**AC1 (main)**  
Traces to: OB-R06, OB-R07, AD-06, createCredential  
**Given** participant P has status OFFBOARDING or OFFBOARDED  
**When** a caller allowed to create credentials (IATTR_M or APPLICANT) invokes POST /tier1/v2/participants/{participantId}/credentials for P  
**Then** the caller receives a 409 Conflict response with problem type urn:problem-type:simpl:identityProvider:invalidState  
**And** no credential is created for P

**AC2 (main)**  
Traces to: OB-R06, OB-R07, AD-06, updateParticipantCSR  
**Given** participant P has status OFFBOARDING or OFFBOARDED  
**When** a CSR with a valid dNSName is uploaded through PUT /tier1/v2/participants/{participantId}/csr for P  
**Then** the answer is 409 Conflict with problem type urn:problem-type:simpl:identityProvider:invalidState  
**And** no CSR is accepted and no agent is recorded

**AC3 (main)**  
Traces to: OB-R06, AD-06, updateCredential, M3, m30  
**Given** participant P has status OFFBOARDING and holds a SUSPENDED credential C (an OFFBOARDED participant has no SUSPENDED credential left)  
**When** PATCH /tier1/v2/credentials/{credentialId} for C asks status VALID, with a reason  
**Then** the answer is 409 Conflict with problem type urn:problem-type:simpl:identityProvider:invalidState  
**And** C stays SUSPENDED

**AC4 (main)**  
Traces to: OB-R06, OB-R07, AD-06, I7, requestCredentialsRenewalForParticipant, M4  
**Given** participant P has status OFFBOARDING and its agent still holds a SUSPENDED credential C  
**When** the agent of P asks for a renewal through the Tier 2 operation POST /credentials/renew (requestCredentialsRenewalForParticipant)  
**Then** the answer is 409 Conflict with problem type urn:problem-type:simpl:identityProvider:invalidState  
**And** no renewal request is stored and no new or renewed credential is issued

**AC5 (main)**  
Traces to: OB-R06, AD-06, createParticipantAutomaticRenewal, updateParticipantAutomaticRenewal  
**Given** participant P has status OFFBOARDING or OFFBOARDED  
**When** POST or PUT /tier1/v2/participants/{participantId}/automaticRenewal is invoked for P  
**Then** the answer is 409 Conflict with problem type urn:problem-type:simpl:identityProvider:invalidState  
**And** the automatic renewal settings of P do not change

**AC6 (main)**  
Traces to: OB-R06, OB-R07, AD-06  
**Given** participant P has an automatic renewal configured and a credential that reaches its renewal moment while P has status OFFBOARDING or OFFBOARDED  
**When** the automatic renewal would run  
**Then** no renewed credential is issued for P

**AC7 (main)**  
Traces to: OB-R05, AD-05, AD-06, updateCredential, M3, m30  
**Given** participant P has status OFFBOARDING and holds a VALID or SUSPENDED credential C  
**When** PATCH /tier1/v2/credentials/{credentialId} for C asks status REVOKED, with a reason  
**Then** the answer is not 409  
**And** C is REVOKED

**AC8 (corner)**  
Traces to: AD-06, createCredential, updateParticipantCSR, updateCredential, M4  
**Given** participant P has status ACTIVE  
**When** a credential is created (also as a manual renewal), a CSR is uploaded on Tier 1 or Tier 2, a renewal is requested over Tier 2, a credential is reactivated or set in use, or an automatic renewal is set for P as published  
**Then** none of these is refused with 409 invalidState

**AC9 (corner)**  
Traces to: AD-06, AD-19, D5, updateParticipantCSR  
**Given** participant P has status OFFBOARDED  
**When** a CSR without a subjectAltName of type dNSName is uploaded for P  
**Then** the answer is 400 Bad Request with problem type urn:problem-type:simpl:identityProvider:invalidInput, because 400 comes before 409 in the D5 order

**AC10 (main)**  
Traces to: OB-R06, OB-R07, AD-06, I7, storeCSRFromParticipant, M4  
**Given** participant P has status OFFBOARDING, and its agent can still present a validated proof over Tier 2  
**When** the agent of P stores a CSR with a valid dNSName through the Tier 2 operation PUT /csr (storeCSRFromParticipant)  
**Then** the answer is 409 Conflict with problem type urn:problem-type:simpl:identityProvider:invalidState  
**And** no CSR is accepted and no agent is recorded

**AC11 (corner)**  
Traces to: OB-R06, AD-06, I7, updateCredentialFromParticipant, M4  
**Given** participant P has status OFFBOARDING  
**When** the agent of P sets another credential in use through the Tier 2 operation PATCH /credentials (updateCredentialFromParticipant)  
**Then** the answer is 409 Conflict with problem type urn:problem-type:simpl:identityProvider:invalidState and the credential in use does not change

**AC12 (main)**  
Traces to: OB-R06, OB-R07, AD-06, createCredential, M4  
**Given** participant P has status OFFBOARDING and a pending renewal request  
**When** a user with role IATTR_M uses the Renew action, which invokes POST /tier1/v2/participants/{participantId}/credentials for P  
**Then** the answer is 409 Conflict with problem type urn:problem-type:simpl:identityProvider:invalidState and no credential is issued

**AC13 (corner)**  
Traces to: OB-R07, AD-06, updateParticipantStatus, createCredential, m19  
**Given** participant P is ACTIVE, and a call that creates a credential for P and the call that sets P to OFFBOARDING arrive at the same moment  
**When** the Identity Provider handles both  
**Then** either the credential is issued before the status changes, and the off-boarding then suspends and revokes it, or the creation is refused with 409 invalidState  
**And** no credential of P is issued after the status change to OFFBOARDING
