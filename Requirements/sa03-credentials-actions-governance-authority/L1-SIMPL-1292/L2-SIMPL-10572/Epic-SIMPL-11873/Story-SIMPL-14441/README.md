<!--
key: SIMPL-14441
type: Story
summary: "[API] Dataspace Governance Authority retrieves a credential by its identifier"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-11873]
created: 2025-06-19
updated: 2026-12-01
-->

# SIMPL-14441 - [API] Dataspace Governance Authority retrieves a credential by its identifier

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10572](../../README.md) (L2) › [SIMPL-11873](../README.md) (Epic) › SIMPL-14441 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

user of Dataspace Governance Authority with either Tier 2 identity attributes manager (IATTR_M), or Tier 2 authorization operator (NOTARY)

**I want to**

via an API, retrieve the full details of a credential by its identifier

**So that**

I can inspect the credential

**Acceptance Criteria:**

1. **GIVEN** I am an authenticated user with the NOTARY or IATTR_M roles\
    **AND** a credential with the specified credentialId exists\
    **WHEN** I send a GET /credentials/{credentialId} request\
    **THEN** the API returns HTTP 200 OK\
    **AND** the response contains the credential with the following fields:\
    status (enumeration: VALID, EXPIRED, REVOKED, SUSPENDED) - the current status of the credential\
    lastStatusChangeDate (timestamp) - timestamp of the latest status transition\
    issuanceDate (timestamp) - when the credential was issued\
    expiryDate (timestamp) - when the credential expires\
    credentialId (string) - the credential's unique identifier, as a public key hash (SHA-384)\
    content (PEM format) - the credential content in X.509 format\
    participant (object) - information about the participant the credential was issued
2. **GIVEN** I am an authenticated user with the NOTARY or IATTR_M roles\
    **AND** the specified credentialId is not a valid identifier\
    **WHEN** I send a GET /credentials/{credentialId} request\
    **THEN** the API returns HTTP 400 Bad Request
3. **GIVEN** I am an authenticated user with the NOTARY or IATTR_M roles\
    **AND** no credential with the specified credentialId exists\
    **WHEN** I send a GET /credentials/{credentialId} request\
    **THEN** the API returns HTTP 404 Not Found
4. **GIVEN** I am an authenticated user without the NOTARY or IATTR_M roles\
    **WHEN** I send a GET /credentials/{credentialId}request\
    **THEN** the API returns HTTP 403 Forbidden
5. **GIVEN** I am an unauthenticated user\
    **WHEN** I send a GET /credentials/ {credentialId} request\
    **THEN** the API returns HTTP 401 Unauthorized

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-11873 - Dataspace Governance Authority - Credentials information on participants](../README.md) (Epic)

