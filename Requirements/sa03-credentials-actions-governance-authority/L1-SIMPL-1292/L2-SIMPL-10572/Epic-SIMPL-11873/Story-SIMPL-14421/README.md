<!--
key: SIMPL-14421
type: Story
summary: "[API] Dataspace Governance Authority retrieves a participant certificate signing request"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-11873]
created: 2025-06-18
updated: 2026-12-01
-->

# SIMPL-14421 - [API] Dataspace Governance Authority retrieves a participant certificate signing request

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10572](../../README.md) (L2) › [SIMPL-11873](../README.md) (Epic) › SIMPL-14421 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

user of Dataspace Governance Authority with Tier 2 identity attributes manager (IATTR_M) or Tier 2 authorization operator (NOTARY) roles

**I want to**

via an API, retrieve the certificate signing request (CSR) associated with a participant

**So that**

I can inspect the public key material submitted by the participant before issuing their credentials

**Acceptance Criteria:**

1. **GIVEN** I am an authenticated user with the NOTARY or IATTR_M roles\
    **AND** the participant with the specified participantId exists\
    **AND** a CSR is available for that participant\
    **WHEN** I send a GET /participants/{participantId}/csr request\
    **THEN** the API returns HTTP 200 OK\
    **AND** the response contains the certificate signing request content (string, PEM format) and the subject information contained in the CSR (commonName, organization, organizationalUnit, country - all strings)
2. **GIVEN** I am an authenticated user with the NOTARY or IATTR_M roles\
    **AND** the specified participantId is not an UUID\
    **WHEN** I send a GET /participants/{participantId}/csr request\
    **THEN** the API returns HTTP 400 Bad request
3. **GIVEN** I am an authenticated user with the NOTARY or IATTR_M roles\
    **AND** the participant with the specified participantId does not exist\
    **WHEN** I send a GET /participants/ {participantId}/csr request\
    **THEN** the API returns HTTP 404 Not Found
4. **GIVEN** I am an authenticated user with the NOTARY or IATTR_M roles\
    **AND** the participant with the specified participantId exists\
    **AND** the participant has no CSR available\
    **WHEN** I send a GET /participants/{participantId}/csr request\
    **THEN** the API returns HTTP 404 Not Found
5. **GIVEN** I am an authenticated user without the NOTARY or IATTR_M roles\
    **WHEN** I send a GET /participants/{participantId}/csr request\
    **THEN** the API returns HTTP 403 Forbidden
6. **GIVEN** I am an unauthenticated user\
    **WHEN** I send a GET /participants/{participantId}/csr request\
    **THEN** the API returns HTTP 401 Unauthorized

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-11873 - Dataspace Governance Authority - Credentials information on participants](../README.md) (Epic)

