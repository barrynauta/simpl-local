<!--
key: SIMPL-14440
type: Story
summary: "[API] Dataspace Governance Authority issues a credential to a participant"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-10592]
created: 2025-06-19
updated: 2026-12-01
-->

# SIMPL-14440 - [API] Dataspace Governance Authority issues a credential to a participant

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10572](../../README.md) (L2) › [SIMPL-10592](../README.md) (Epic) › SIMPL-14440 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

user of Dataspace Governance Authority with Tier 2 identity attributes manager (IATTR_M) role

**I want to**

via an API, issue a credential to a participant

**So that**

I can provide the participant new identity credential

**Acceptance Criteria:**

1. **GIVEN** I am an authenticated user with the IATTR_M role\
    **AND** the participant with the specified participantId exists\
    **WHEN** I send a POST /participants/{participantId}/credentials request\
    **THEN** the API issues the credential to the participant\
    **AND** returns HTTP 200 Created\
    **AND** the response contains the issued credential with the following fields:\
    status (enumeration: VALID, EXPIRED, REVOKED, SUSPENDED) - status of the issued credential, set to VALID\
    lastStatusChangeDate (timestamp) - timestamp of the latest status change\
    issuanceDate (timestamp) - timestamp when the credential was issued\
    expiryDate (timestamp) - when the credential expires\
    credentialId (string) - public key hash (SHA-384) bound to the credential\
    content (PEM format) - the credential content as an X.509 certificate\
    participant (object) - participant's information\
    **AND** any open renewal request issued by the participant is closed
2. **GIVEN** I am an authenticated user with the IATTR_M role\
    **AND** the specified participantId is not a valid UUID\
    **WHEN** I send a POST /participants/{participantId}/credentials request\
    **THEN** the API returns HTTP 400 Bad Request
3. **GIVEN** I am an authenticated user with the IATTR_M role\
    **AND** the participant with the specified participantId does not exist\
    **WHEN** I send a POST /participants/ {participantId}/credentials request\
    **THEN** the API returns HTTP 404 Not Found
4. **GIVEN** I am an authenticated user with the IATTR_M role\
    **AND** the participant with the specified participantId exists\
    **AND** the specified participant doesn't have an associated CSR\
    **WHEN** I send a POST /participants/{participantId}/credentials request\
    **THEN** the API returns HTTP 422 Unprocessable Entity
5. **GIVEN** I am an authenticated user without the NOTARY or IATTR_M roles\
    **WHEN** I send a POST /participants/{participantId}/credentials request\
    **THEN** the API returns HTTP 403 Forbidden
6. **GIVEN** I am an unauthenticated user\
    **WHEN** I send a POST /participants/{participantId}/credentials request\
    **THEN** the API returns HTTP 401 Unauthorized

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-10592 - Dataspace Governance Authority - Actions on participant's credentials](../README.md) (Epic)

