# OFFB-15: [API] Identity Provider refuses new credentials for a participant that is not Active
- Status: Draft
- Type: Story
- Created: 2026-12-04
- Source: step 3 of the simpl-offboarding experiment (03-user-stories)

## Description and acceptance criteria

**As a**

Governance Authority Representative with role IATTR_M

**I want** to

have the Identity Provider answer 409 invalidState to every way of giving a participant that is not ACTIVE a new or renewed credential: creating a credential, accepting a CSR, manual renewal, automatic renewal and reactivating a suspended credential, on Tier 1 and on the Tier 2 operations the participant's own agent uses (storing a CSR, requesting a renewal, setting the credential in use), while suspending and revoking stay allowed in every status

**So that**

no new credential is issued from the moment the off-boarding marks the participant, and an offboarded participant can never obtain one again.

Note: The step 2 changes file now lists every operation concerned (added after S6): createCredential, updateParticipantCSR, updateCredential (reactivation and renewal), createParticipantAutomaticRenewal and updateParticipantAutomaticRenewal.

Note (validation round 2, M3, M4, m19): updateCredential renews nothing (its body has only status and reason, and reason is required): the manual renewal behind the Renew action is createCredential for a participant with a renewal request, and participants ask for CSRs and renewals over Tier 2 (storeCSRFromParticipant, requestCredentialsRenewalForParticipant, updateCredentialFromParticipant), which now answer 409 as well (identityprovider-tier2-v2-offboarding-changes.yaml). The status change and every issuing operation take the same lock on the participant record, so no credential is issued after OFFBOARDING is set.

Traces to: OB-R06, OB-R07, BP-OB.05, AD-06, I7, createCredential, updateParticipantCSR, updateCredential, createParticipantAutomaticRenewal, updateParticipantAutomaticRenewal, storeCSRFromParticipant, requestCredentialsRenewalForParticipant, updateCredentialFromParticipant

Acceptance criteria: to be written in step 4.
