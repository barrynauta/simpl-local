<!--
key: SIMPL-14968
type: Story
summary: "[API] Applicant submits or replace a certificate signing request"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-10592]
created: 2025-07-03
updated: 2026-12-01
-->

# SIMPL-14968 - [API] Applicant submits or replace a certificate signing request

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10572](../../README.md) (L2) › [SIMPL-10592](../README.md) (Epic) › SIMPL-14968 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

user responsible for onboarding an applicant dataspace participant logged in to the Public Dataspace Onboarding Site (APPLICANT), willing to create an onboarding request

**I want to**

via an API, submit or replace the certificate signing request (CSR) associated with my participant agent

**So that**

I can store or update the public key material needed to issue the participant's credentials

**Acceptance Criteria:**

1. **GIVEN** I am an authenticated user with the APPLICANT role\
    **AND** the participant with the specified participantId exists\
    **AND** the request body contains a CSR (PEM format)\
    **AND** I am authorised to operate on the specified participant agent (is the same APPLICANT user that initiated the onboarding request and followed the onboarding procedure)"\
    **WHEN** I send a PUT /participants/{participantId}/csr request\
    **THEN** the API stores or replaces the CSR\
    **AND** returns HTTP 204 No Content
2. **GIVEN** I am an authenticated user with the APPLICANT role\
    **AND** the specified participantId is not a valid UUID\
    **WHEN** I send a PUT /participants/{participantId}/csr request\
    **THEN** the API returns HTTP 400 Bad Request
3. **GIVEN** I am an authenticated user with the APPLICANT role\
    **AND** the participant with the specified participantId does not exist\
    **WHEN** I send a PUT /participants/{participantId}/csr request\
    **THEN** the API returns HTTP 404 Not Found
4. **GIVEN** I am an authenticated user with the APPLICANT rolee\
    **AND** the request body does not contain a valid PEM-encoded CSR string\
    **WHEN** I send a PUT /participants/{participantId}/csr request\
    **THEN** the API returns HTTP 400 Bad Request
5. **GIVEN** I am an authenticated user with the APPLICANT role\
    **AND** the participant with the specified participantId exists\
    **AND** the participant in the request is not the same I followed during the onboarding procedure\
    **WHEN** I send a PUT /participants/{participantId}/csr request\
    **THEN** the API returns HTTP 403 Forbidden
6. **GIVEN** I am an authenticated user without the APPLICANT roles ("*Note to testers: this is also applicable to NOTARY or IATTR_M roles, see SIMPL-14422")*\
    **WHEN** I send a PUT /participants/{participantId}/csr request\
    **THEN** the API returns HTTP 403 Forbidden
7. **GIVEN** I am an unauthenticated user\
    **WHEN** I send a PUT /participants/{participantId}/csr request\
    **THEN** the API returns HTTP 401 Unauthorized

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-10592 - Dataspace Governance Authority - Actions on participant's credentials](../README.md) (Epic)

