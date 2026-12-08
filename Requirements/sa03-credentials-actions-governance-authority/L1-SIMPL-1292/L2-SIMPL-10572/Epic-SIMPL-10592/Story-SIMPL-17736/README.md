<!--
key: SIMPL-17736
type: Story
summary: "[API] Applicant requests issuance (and download) of their participant's credential"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "No"
components: [IAA]
parents: [SIMPL-10592]
created: 2025-09-03
updated: 2026-12-01
-->

# SIMPL-17736 - [API] Applicant requests issuance (and download) of their participant's credential

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10572](../../README.md) (L2) › [SIMPL-10592](../README.md) (Epic) › SIMPL-17736 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **No**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This user story updates the access logic for SIMPL-14440 to also allow users with the APPLICANT role to obtain the credential for the participant they personally onboarded. Existing permissions for IATTR_M remain unchanged. APPLICANT access is strictly scoped to their own participant and is further restricted once the credential has been installed by the participant's agent.*

**As a**

Dataspace Governance Authority end user with the IATTR_M (Tier 2 identity attributes manager) or APPLICANT role

**I want to**

request issuance of a participant credential (and receive the credential content)

**So that**

the participant's agent can install the credential and participate in trusted data exchanges

**Acceptance Criteria:**

1. **GIVEN** I am an authenticated user with the IATTR_M  role\
    **AND** the participant with the specified participantId exists\
    **WHEN** I send a POST /participants/{participantId}/credentials request\
    **THEN** the API returns HTTP 200 OK
2. **GIVEN** I am an authenticated user with the APPLICANT role\
    **AND** the specified participantId is the participant I onboarded\
    **AND** the participant does not have an installed credential yet\
    **WHEN** I send a POST /participants/{participantId}/credentials request\
    **THEN** the API returns HTTP 200 OK
3. **GIVEN** I am an authenticated user with the APPLICANT role\
    **AND** the specified participantId is the participant I onboarded\
    **AND** the participant already has an installed credential\
    **WHEN** I send a POST /participants/{participantId}/credentials request (i.e., I try to download/obtain the credential again)\
    **THEN** the API returns HTTP 403 Forbidden.
4. **GIVEN** I am an authenticated user with the APPLICANT role\
    **AND** the specified participantId does not correspond to the participant I onboarded\
    **WHEN** I send a POST /participants/{participantId}/credentials request\
    **THEN** the API returns HTTP 403 Forbidden.
5. **GIVEN** I am an authenticated user without the IATTR_M, or APPLICANT role\
    **WHEN** I send a POST /participants/{participantId}/credentials request\
    **THEN** the API returns HTTP 403 Forbidden.
6. **GIVEN** I am not authenticated\
    **WHEN** I send a POST /participants/{participantId}/credentials request\
    **THEN** the API returns HTTP 401 Unauthorized.
7. **GIVEN** I am an authenticated user with one of the permitted roles\
    **AND** the provided participantId is not a valid UUID\
    **WHEN** I send a POST /participants/{participantId}/credentials request\
    **THEN** the API returns HTTP 400 Bad Request.
8. **GIVEN** I am an authenticated user with one of the permitted roles\
    **AND** the participant with the specified participantId does not exist\
    **WHEN** I send a POST /participants/{participantId}/credentials request\
    **THEN** the API returns HTTP 404 Not Found.
9. **GIVEN** I am an authenticated user with one of the permitted roles\
    **AND** a prerequisite for issuance is missing or invalid (e.g., no CSR available or participant state invalid for issuance)\
    **WHEN** I send a POST /participants/{participantId}/credentials request\
    **THEN** the API returns HTTP 422 Unprocessable Entity.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-10592 - Dataspace Governance Authority - Actions on participant's credentials](../README.md) (Epic)

