<!--
key: SIMPL-14442
type: Story
summary: "[API] Dataspace Governance Authority updates the status of a credential"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-10592]
created: 2025-06-19
updated: 2026-12-01
-->

# SIMPL-14442 - [API] Dataspace Governance Authority updates the status of a credential

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10572](../../README.md) (L2) › [SIMPL-10592](../README.md) (Epic) › SIMPL-14442 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

user of Dataspace Governance Authority with Tier 2 identity attributes manager (IATTR_M) role

**I want to**

via an API, update the status of an existing credential.

The allowed status transitions are:

- from valid to suspended
- from valid to revoked
- from expired to revoked
- from suspended to valid
- from suspended to revoked

**So that**

I can mark the credential as suspended, revoked, or valid

**Acceptance Criteria:**

1. **GIVEN** I am an authenticated user with the IATTR_M role\
    **AND** the credential with the specified credentialId exists\
    **AND** the request body contains a valid status value\
    **WHEN** I send a PATCH /credentials/ {credentialId} request\
    **AND** in the request body I specify the new status for the credential\
    **THEN** the API returns HTTP 200 OK\
    **AND** the API updates the status of the credential\
    **AND** the response contains the credential with the following fields:\
    status (enumeration: VALID, EXPIRED, REVOKED, SUSPENDED) - the current status of the credential\
    lastStatusChangeDate (timestamp) - timestamp of the latest status transition\
    issuanceDate (timestamp) - when the credential was issued\
    expiryDate (timestamp) - when the credential expires\
    credentialId (string) - the credential's unique identifier, as a public key hash (SHA-384)\
    content (PEM format) - the credential content in X.509 format\
    participant (object) - information about the participant the credential was issued
2. **GIVEN** I am an authenticated user with the IATTR_M role\
    **AND** the specified credentialId is not a valid identifier\
    **WHEN** I send a PATCH /credentials/{credentialId} request\
    **THEN** the API returns HTTP 400 Bad Request \
    **AND** the error detail property contains the message "Invalid credential ID"
3. **GIVEN** I am an authenticated user with the IATTR_M role\
    **AND** the credential with the specified credentialId exists\
    **AND** the request body contains a status value that is not allowed according to the credential status transition rules\
    **WHEN** I send a PATCH /credentials/{credentialId} request\
    **THEN** the API returns HTTP 400 Bad Request\
    **AND** the credential status is not changed\
    **AND** the error detail property contains the message:\
    "You can't change the status for the certificate with id \<credential_id> from \<old_status> to \<new_status>"
4. **GIVEN** I am an authenticated user with the IATTR_M role\
    **AND** no credential with the specified credentialId exists\
    **WHEN** I send a PATCH /credentials/{credentialId} request\
    **THEN** the API returns HTTP 404 Not Found
5. **GIVEN** I am an authenticated user without the IATTR_M role\
    **WHEN** I send a PATCH /credentials/ {credentialId} request\
    **THEN** the API returns HTTP 403 Forbidden
6. **GIVEN** I am an unauthenticated user\
    **WHEN** I send a PATCH /credentials/{credentialId} request\
    **THEN** the API returns HTTP 401 Unauthorized

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-10592 - Dataspace Governance Authority - Actions on participant's credentials](../README.md) (Epic)

