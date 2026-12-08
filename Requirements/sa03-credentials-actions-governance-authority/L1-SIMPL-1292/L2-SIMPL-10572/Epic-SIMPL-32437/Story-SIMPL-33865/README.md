<!--
key: SIMPL-33865
type: Story
summary: "[API] Governance Authority updates the status of a ParticipantCredentials for a Participant"
status: DevTeam PBI is ready for Implementation check
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-32437]
created: 2026-09-24
updated: 2026-12-01
-->

# SIMPL-33865 - [API] Governance Authority updates the status of a ParticipantCredentials for a Participant

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10572](../../README.md) (L2) › [SIMPL-32437](../README.md) (Epic) › SIMPL-33865 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

user of the Dataspace Governance Authority with the Tier 2 identity attributes manager role (IATTR_M)

**I want to**

suspend or revoke, via API, a participant credential identified by its unique identifier

**so that**

the lifecycle state of the participant credential is kept up to date, and verifiers can detect its new state through the related bitstring status list.

**Acceptance criteria**

1. **GIVEN** I am an authenticated user with the IATTR_M role\
    **WHEN** I invoke PATCH /tier1/v2/ssi/credentials/{credentialId} (1)\
    **AND** the credentialId is a UUID\
    **AND** the specified credentialId exists\
    **AND** the request body sets the status of the participant credential to SUSPEND\
    **THEN** I receive a 200 OK response\
    **AND** the bit of the participant credential in the related suspension bitstring status list is updated\
    **AND** the participant credential is suspended\
    **AND** the response body contains the details of the updated participant credential.
2. **GIVEN** I am an authenticated user with the IATTR_M role\
    **WHEN** I invoke PATCH /tier1/v2/ssi/credentials/{credentialId}\
    **AND** the credentialId is a UUID\
    **AND** the specified credentialId exists\
    **AND** the request body sets the status of the participant credential to UNSUSPEND\
    **THEN** I receive a 200 OK response\
    **AND** the bit of the participant credential in the related suspension bitstring status list is updated\
    **AND** the participant credential is unsuspended\
    **AND** the response body contains the details of the updated participant credential.
3. **GIVEN** I am an authenticated user with the IATTR_M role\
    **WHEN** I invoke PATCH /tier1/v2/ssi/credentials/{credentialId}\
    **AND** the credentialId is a UUID\
    **AND** the specified credentialId exists\
    **AND** the request body sets the status of the participant credential to REVOKE\
    **AND** the bit of the participant credential in the related revocation bitstring status list is false (i.e. the participant credential has not already been revoked)\
    **THEN** I receive a 200 OK response\
    **AND** the bit of the participant credential in the related revocation bitstring status list is set to true\
    **AND** the participant credential is revoked\
    **AND** the response body contains the details of the updated participant credential.
4. **GIVEN** I am an authenticated user with the IATTR_M role\
    **WHEN** I invoke PATCH /tier1/v2/ssi/credentials/{credentialId}\
    **AND** the credentialId is a UUID\
    **AND** the specified credentialId exists\
    **AND** the request body sets the status of the participant credential to REVOKE\
    **AND** the bit of the participant credential in the related revocation bitstring status list is true (i.e. the participant credential has already been revoked)\
    **THEN** I receive a 200 OK response\
    **AND** the participant credential and the bitstring status list is not modified.
5. **GIVEN** I am an authenticated user with the IATTR_M role\
    **WHEN** I invoke PATCH /tier1/v2/ssi/credentials/{credentialId}\
    **AND** the credentialId is a UUID\
    **AND** the specified credentialId does not exist in the system\
    **THEN** I receive a 404 Not Found response.
6. **GIVEN** I am an authenticated user with the IATTR_M role\
    **WHEN** I invoke PATCH /tier1/v2/ssi/credentials/{credentialId}\
    **AND** the path parameter credentialId is not in a valid UUID format\
    **THEN** I receive a 400 Bad Request response.
7. **GIVEN** I am an authenticated user with the IATTR_M role\
    **WHEN** I invoke PATCH /tier1/v2/ssi/credentials/{credentialId}\
    **AND** the credentialId is a UUID\
    **AND** the specified credentialId exists\
    **AND** the request body is malformed, or its status is missing or neither UNSUSPEND, SUSPEND nor REVOKE\
    **THEN** I receive a 400 Bad Request response\
    **AND** the participant credential and the bitstring status list are not modified.
8. **GIVEN** I am an authenticated user without the IATTR_M role\
    **WHEN** I invoke PATCH /tier1/v2/ssi/credentials/{credentialId}\
    **THEN** I receive a 403 Forbidden response\
    **AND** the participant credential and the bitstring status list are not modified.
9. **GIVEN** I am not authenticated\
    **WHEN** I invoke PATCH /tier1/v2/ssi/credentials/{credentialId}\
    **THEN** I receive a 401 Unauthorized response.

(1) Update the Tier 1 Gateway configuration to place this endpoint under the RBAC protected URLs

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-32437 - Dataspace Governance Authority - Credentials information on participants (Extension)](../README.md) (Epic)

