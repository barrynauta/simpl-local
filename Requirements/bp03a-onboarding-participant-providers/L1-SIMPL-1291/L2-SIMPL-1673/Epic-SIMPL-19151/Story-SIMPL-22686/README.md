<!--
key: SIMPL-22686
type: Story
summary: "[API] Applicant registered with Keycloak creates an onboarding request"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-19151]
created: 2025-12-31
updated: 2026-12-01
-->

# SIMPL-22686 - [API] Applicant registered with Keycloak creates an onboarding request

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1291](../../../README.md) (L1) › [SIMPL-1673](../../README.md) (L2) › [SIMPL-19151](../README.md) (Epic) › SIMPL-22686 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This user story improves SIMPL-21602, by allowing users registered with Keycloak to create an onboarding request that use the Keycloak profile information automatically instead of prompting first name, last name and email to the user.*

---

**As A**

user responsible for onboarding an applicant dataspace participant logged in to the public dataspace onboarding site (APPLICANT), willing to create a new onboarding request after an eIDAS login

**I want to**

via API, create my onboarding request by using some of the attributes coming from my Keycloak registration info

**So that**

I can avoid manual insertion of my Keycloak profile information when creating my onboarding request

**Acceptance Criteria**

1. **GIVEN** I have registered using the Keycloak registration form\
    **AND** I have not created an onboarding request yet\
    **AND** I have no roles assigned\
    **AND** I have no pending roles request opened \
    **WHEN** I call POST v2/onboardingRequests with my organisation name and participant type\
    **THEN** I receive a 201 created response\
    **AND** the onboarding request is created\
    **AND** I am assigned the APPLICANT role\
    **AND** my Keycloak profile information are linked to my onboarding request ^(1)^
2. **GIVEN** I have registered using the Keycloak registration form\
    **AND** I have not created an onboarding request yet\
    **AND** I have no roles assigned\
    **AND** I have no pending roles request opened \
    **WHEN** I call POST v2/onboardingRequests\
    **AND** participant type or organisation name is missing \
    **THEN** I receive a 400 Bad Request\
    **AND** the message outlines which field is missing
3. **GIVEN** I have registered using the Keycloak registration form\
    **AND** I have already created an onboarding request\
    **WHEN** I call POST v2/onboardingRequests with my organisation name and participant type\
    **THEN** I receive a 409 Conflict response\
    **AND** the message says that an applicant can create only one onboarding request
4. **GIVEN** that I am logged in with a role different from APPLICANT\
    **WHEN** I call POST v2/onboardingRequests\
    **THEN** I receive a 403 Forbidden response
5. **GIVEN** that I am not authenticated\
    **WHEN** I call POST v2/onboardingRequests\
    **THEN** I receive a 401 Unauthorized
6. **GIVEN** that I am authenticated\
    **AND** I have pending open roles requests\
    **WHEN** I call POST v2/onboardingRequests\
    **THEN** I receive a 403 Forbidden

*(1) Note for testers: this can be tested by invoking the GET /onboardingRequest/{onboardingRequestsId} API and ensure that the applicant information is part of the response*

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19151 - Onboarding organizations via eIDAS](../README.md) (Epic)

