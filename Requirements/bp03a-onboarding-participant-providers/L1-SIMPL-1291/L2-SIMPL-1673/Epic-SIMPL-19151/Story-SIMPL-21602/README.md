<!--
key: SIMPL-21602
type: Story
summary: "[API] Applicant authenticated with eIDAS creates onboarding request"
status: DevTeam PBI is ready for Implementation check
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-19151]
created: 2025-12-01
updated: 2026-12-01
-->

# SIMPL-21602 - [API] Applicant authenticated with eIDAS creates onboarding request

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1291](../../../README.md) (L1) › [SIMPL-1673](../../README.md) (L2) › [SIMPL-19151](../README.md) (Epic) › SIMPL-21602 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*The API to create an onboarding request is currently public, and no authentication is required SIMPL-5123.*

*This new story describes a new version of the API that allows users authenticated with eIDAS to create an onboarding request. Additionally, the onboarding request creation operation will use the attributes retrieved from the eIDAS identity of the logged-in user.*

*Additional remarks related to\[REDACTED\] the future implementation of this new flow will enable the following:*

- *moving the manual registration to Keycloak, will allow us to rely only on this new API to create new onboarding requests. In this case, only first name, last name and email will be prefilled in the onboarding creation form*
- *creating a dedicated realm only for applicants will allow to assign the APPLICANT role automatically to all users who wants to onboard. By separating applicants from standard Simpl-Open users, checking opened roles requests will be not necessary, as applicant will be not allowed to create them.*

*During the transition period, both APIs will remain available.*

---

**As A**

user responsible for onboarding an applicant dataspace participant logged in to the public dataspace onboarding site (APPLICANT), willing to create a new onboarding request after an eIDAS login

**I want to**

via API, create my onboarding request by using some of the attributes coming from my eID identity

**So that**

My onboarding request is linked to my eID profile information

**Acceptance Criteria**

1. **GIVEN** I am logged in using eIDAS as a Natural Person\
    **AND** I have not created an onboarding request yet\
    **AND** I have no roles assigned\
    **AND** I have no pending roles request opened \
    **WHEN** I call POST v2/onboardingRequests with my organisation name and participant type\
    **THEN** I receive a 201 created response\
    **AND** the onboarding request is created\
    **AND** my firstName, lastName, and emailAddress are automatically populated from my eIDAS identity information\
    **AND** I am assigned the APPLICANT role
2. **GIVEN** I am logged in as Applicant using eIDAS as a Legal Person\
    **AND** I have not created an onboarding request yet\
    **WHEN** I call POST v2/onboardingRequests with my organisation name and participant type\
    **THEN** I receive a 201 created response\
    **AND** the onboarding request is created\
    **AND** firstName, lastName, and emailAddress are automatically populated from the eIDAS Legal Person identity information (prioritising Legal Email Address over legal representative's email)
3. **GIVEN** I am logged in as Applicant using eIDAS as a Legal Person\
    **AND** I have not created an onboarding request yet\
    **WHEN** I call POST v2/onboardingRequests\
    **AND** at least one field among first name, last name, email address, participant type and organisation name are missing from both the request and the eIDAS identity of the user \
    **THEN** I receive a 400 Bad Request\
    **AND** the message outlines which information is missing
4. **GIVEN** I am logged in as Applicant using eIDAS as a Legal Person\
    **AND** I have not created an onboarding request yet\
    **WHEN** I call POST v2/onboardingRequests\
    **AND** at least one field among first name, last name, email address and organisation does not match the eIDAS identity of the user \
    **THEN** I receive a 400 Bad Request\
    **AND** the message outlines which parameter does not match
5. **GIVEN** I am logged in as Applicant using eIDAS as a Natural or Legal Person\
    **AND** I have already created an onboarding request\
    **WHEN** I call POST v2/onboardingRequests with my organisation name and participant type\
    **THEN** I receive a 409 Conflict response\
    **AND** the message says that an applicant can create only one onboarding request
6. **GIVEN** that I am logged in with a role different from APPLICANT\
    **WHEN** I call POST v2/onboardingRequests\
    **THEN** I receive a 403 Forbidden response
7. **GIVEN** that I am not authenticated\
    **WHEN** I call POST v2/onboardingRequests\
    **THEN** I receive a 401 Unauthorized
8. **GIVEN** that I am authenticated\
    **AND** I have pending open roles requests\
    **WHEN** I call POST v2/onboardingRequests\
    **THEN** I receive a 403 Forbidden

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19151 - Onboarding organizations via eIDAS](../README.md) (Epic)

