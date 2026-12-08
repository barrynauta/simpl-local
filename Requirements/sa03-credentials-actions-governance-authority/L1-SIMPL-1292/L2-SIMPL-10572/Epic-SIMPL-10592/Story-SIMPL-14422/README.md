<!--
key: SIMPL-14422
type: Story
summary: "[API] Dataspace Governance Authority submits or replace a participant certificate signing request"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-10592]
created: 2025-06-18
updated: 2026-12-01
-->

# SIMPL-14422 - [API] Dataspace Governance Authority submits or replace a participant certificate signing request

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10572](../../README.md) (L2) › [SIMPL-10592](../README.md) (Epic) › SIMPL-14422 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

user of Dataspace Governance Authority with either Tier 2 identity attributes manager (IATTR_M), or Tier 2 authorization operator (NOTARY)

**I want to**

via an API, submit or replace the certificate signing request (CSR) associated with any participant

**So that**

I can store or update the public key material needed to issue that participant's credentials

**Acceptance Criteria:**

1. **GIVEN** I am an authenticated user with the NOTARY, or IATTR_M roles\
    **AND** the participant with the specified participantId exists\
    **WHEN** I send a PUT /participants/{participantId}/csr request\
    **AND** the request body contains a valid CSR (PEM format)\
    **THEN** the API stores or replaces the CSR\
    **AND** returns HTTP 201 Created
2. **GIVEN** I am an authenticated user with the NOTARY or IATTR_M roles\
    **AND** the specified participantId is not a valid UUID\
    **WHEN** I send a PUT /participants/{participantId}/csr request\
    **THEN** the API returns HTTP 400 Bad Request
3. **GIVEN** I am an authenticated user with the NOTARY or IATTR_M roles\
    **AND** the participant with the specified participantId does not exist\
    **WHEN** I send a PUT /participants/{participantId}/csr request\
    **THEN** the API returns HTTP 404 Not Found
4. **GIVEN** I am an authenticated user with the NOTARY or IATTR_M roles\
    **AND** the request body does not contain a valid PEM-encoded CSR string\
    **WHEN** I send a PUT /participants/{participantId}/csr request\
    **THEN** the API returns HTTP 400 Bad Request
5. **GIVEN** I am an authenticated user without the NOTARY, or IATTR_M roles *("Note to testers: this is also applicable to APPLICANT role, see SIMPL-14968)*\
    **WHEN** I send a PUT /participants/{participantId}/csr request\
    **THEN** the API returns HTTP 403 Forbidden
6. **GIVEN** I am an unauthenticated user\
    **WHEN** I send a PUT /participants/{participantId}/csr request\
    **THEN** the API returns HTTP 401 Unauthorized

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-10592 - Dataspace Governance Authority - Actions on participant's credentials](../README.md) (Epic)

