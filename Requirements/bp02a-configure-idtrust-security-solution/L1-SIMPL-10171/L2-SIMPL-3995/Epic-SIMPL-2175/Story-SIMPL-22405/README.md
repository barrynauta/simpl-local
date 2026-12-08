<!--
key: SIMPL-22405
type: Story
summary: "[API][IMPROVEMENT] Dataspace Governance Authority updates onboarding expirationTimeframe and credentialId"
status: DevTeam PBI is ready for Implementation check
priority: Medium
to_integrate: "No"
components: [IAA]
parents: [SIMPL-2175]
created: 2025-12-15
updated: 2026-12-01
-->

# SIMPL-22405 - [API][IMPROVEMENT] Dataspace Governance Authority updates onboarding expirationTimeframe and credentialId

> **Trace:** [BP02A · SIMPL-18783](../../../../README.md) (L0) › [SIMPL-10171](../../../README.md) (L1) › [SIMPL-3995](../../README.md) (L2) › [SIMPL-2175](../README.md) (Epic) › SIMPL-22405 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **No**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This change is required to correctly support the multiple-credential onboarding model, replacing the earlier v1 approach that assumed a single credential per onboarding request.*

*This user story extends the existing onboarding update API previously exposed as PATCH /onboardingRequests/{onboardingRequestId}/expirationTimeframe. The API is now consolidated into PATCH /onboardingRequests/{onboardingRequestId} to support partial updates of additional onboarding request data, specifically the association of a credentialId.*

*The new endpoint enables updating the expiration timeframe and the bound credential independently or together, while preserving backward compatibility and allowing a smooth deprecation of the previous endpoint without disrupting ongoing onboarding processes.*

**As a**

Dataspace Governance Authority user with the Tier2 authorisation operator (NOTARY) or as a user responsible for onboarding a dataspace participant

**I want to**

via an API, update the expirationTimeframe and the credentialId stored on an onboarding request

**So that**

I can store and update the onboarding requests data

**Acceptance Criteria**

1. **GIVEN** I am an authenticated user with the role NOTARY\
    **AND** an onboarding request with the specified onboardingRequestId exists\
    **AND** the request contains a JSON body at least one of the fields\
    *expirationTimeframe* (positive integer number, min 0, max 1000) time frame for automatic rejection of the onboarding request\
    *expirationTimeframeTimeUnit* (enum with possible values equal to HOUR, DAY and YEAR) timeframe unit of measure\
    *credentialId* (Base58BTC of the SHA-384 of the certificate) the unique identifier of the credential bound to the onboarding request\
    **WHEN** I send PATCH /onboardingRequests/{onboardingRequestId}\
    **THEN** the API returns 200 OK\
    **AND** the response body contains the full onboarding request representation\
    **AND** the expirationTimeframe, expirationTimeframeTimeUnit or credentialId fields are updated with the values provided in the request body\
    **AND** any field not provided in the request body remains unchanged
2. **GIVEN** I am an authenticated user with the role APPLICANT\
    **AND** an onboarding request with the specified onboardingRequestId exists\
    **AND** the onboarding request is created by me\
    **AND** the request contains a JSON body with the field\
    *credentialId* (Base58BTC of the SHA-384 of the certificate) the unique identifier of the credential to bound to the onboarding request\
    **WHEN** I send PATCH /onboardingRequests/{onboardingRequestId}\
    **THEN** the API returns 200 OK\
    **AND** the response body contains the full onboarding request representation\
    **AND** the credentialId field is updated with the value provided in the request body
3. **GIVEN** I am an authenticated user with the role NOTARY\
    **AND** an onboarding request with the specified onboardingRequestId exists\
    **AND** the request contains a JSON body with invalid expirationTimeframe (e.g. negative number, string values), expirationTimeframeTimeUnit (e.g. value not in the possible enumeration values), or credentialId (e.g. string not representing a valid Base58BTC)\
    **WHEN** I send PATCH /onboardingRequests/{onboardingRequestId}\
    **THEN** the API returns 400 Bad Request\
    **AND** the system doesn't change the data stored in the onboarding request
4. **GIVEN** I am an authenticated user with the role NOTARY\
    **AND** an onboarding request with the specified onboardingRequestId exists\
    **AND** the request contains a JSON body that does not contain any of the supported fields (expirationTimeframe, expirationTimeframeTimeUnit, credentialId)\
    **WHEN** I send PATCH /onboardingRequests/{onboardingRequestId}\
    **THEN** the API returns 400 Bad Request\
    **AND** the system doesn't change the data stored in the onboarding request
5. **GIVEN** I am an authenticated user with the role NOTARY\
    **AND** the specified onboardingRequestId is not a valid UUID\
    **WHEN** I send PATCH /onboardingRequests/{onboardingRequestId}\
    **THEN** the API returns 400 Bad Request\
    **AND** the system doesn't change the data stored in the onboarding request
6. **GIVEN** I am an authenticated user with the role APPLICANT\
    **AND** an onboarding request with the specified onboardingRequestId exists\
    **AND** the onboarding request is created by me\
    **AND** the request contains a JSON body with an invalid credentialId (e.g. string not representing a valid Base58BTC)\
    **WHEN** I send PATCH /onboardingRequests/{onboardingRequestId}\
    **THEN** the API returns 400 Bad Request\
    **AND** the system doesn't change the data stored in the onboarding request
7. **GIVEN** I am an authenticated user with the role APPLICANT\
    **AND** an onboarding request with the specified onboardingRequestId exists\
    **AND** the onboarding request is created by me\
    **AND** the request contains a JSON body at least one of the fields expirationTimeframe or expirationTimeframeTimeUnit\
    **WHEN** I send PATCH /onboardingRequests/{onboardingRequestId}\
    **THEN** the API returns 400 Bad Request\
    **AND** the system doesn't change the data stored in the onboarding request
8. **GIVEN** I am an authenticated user with the role APPLICANT\
    **AND** an onboarding request with the specified onboardingRequestId exists\
    **AND** the onboarding request is created by me\
    **AND** the request contains a JSON body that does not contain any of the supported fields (credentialId)\
    **WHEN** I send PATCH /onboardingRequests/{onboardingRequestId}\
    **THEN** the API returns 400 Bad Request\
    **AND** the system doesn't change the data stored in the onboarding request
9. **GIVEN** I am an authenticated user with the role APPLICANT\
    **AND** the specified onboardingRequestId is not a valid UUID\
    **WHEN** I send PATCH /onboardingRequests/{onboardingRequestId}\
    **THEN** the API returns 400 Bad Request\
    **AND** the system doesn't change the data stored in the onboarding request
10. **GIVEN** I am an authenticated user with the role APPLICANT\
    **AND** an onboarding request with the specified onboardingRequestId exists\
    **AND** the onboarding request is not created by me\
    **WHEN** I send PATCH /onboardingRequests/{onboardingRequestId}\
    **THEN** the API returns 400 Bad Request\
    **AND** the system doesn't change the data stored in the onboarding request
11. **GIVEN** I am an authenticated user with the role APPLICANT\
    **AND** the specified onboardingRequestId is a valid UUID\
    **AND** no onboarding request exists with that identifier\
    **WHEN** I send PATCH /onboardingRequests/{onboardingRequestId}\
    **THEN** the API returns 400 Bad Request *(note to the testers this prevents enumeration from APPLICANTs of the existing onboarding requests)*
12. **GIVEN** I am an authenticated user with the role NOTARY\
    **AND** the specified onboardingRequestId is a valid UUID\
    **AND** no onboarding request exists with that identifier\
    **WHEN** I send PATCH /onboardingRequests/{onboardingRequestId}\
    **THEN** the API returns 404 Not Found
13. **GIVEN** that I am not authenticated\
    **WHEN** I send PATCH /onboardingRequests/{onboardingRequestId}\
    **THEN** the API returns 401 Unauthorised
14. **GIVEN** I am an authenticated user without the NOTARY or APPLICANT role\
    **WHEN** I send PATCH /onboardingRequests/{onboardingRequestId}\
    **THEN** the API returns 403 Forbidden

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2175 - Onboarding Process Governance Framework - resources/documents](../README.md) (Epic)

