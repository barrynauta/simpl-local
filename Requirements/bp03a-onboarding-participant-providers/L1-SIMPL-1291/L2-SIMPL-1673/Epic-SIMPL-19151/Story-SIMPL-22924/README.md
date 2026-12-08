<!--
key: SIMPL-22924
type: Story
summary: "[API][IMPROVEMENT] Applicant authenticated with eIDAS creates onboarding request without prefill checks"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-19151]
created: 2026-01-09
updated: 2026-12-01
-->

# SIMPL-22924 - [API][IMPROVEMENT] Applicant authenticated with eIDAS creates onboarding request without prefill checks

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1291](../../../README.md) (L1) › [SIMPL-1673](../../README.md) (L2) › [SIMPL-19151](../README.md) (Epic) › SIMPL-22924 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This story deprecates some functionalities described in SIMPL-21602.*

*SIMPL-21608 describes how data from eIDAS documents can be used to prefill the onboarding form and prevent updates to those fields. SIMPL-21602 enforces these constraints at the backend level. This feature was designed to accommodate both onboarding requests created by eIDAS-logged-in users and users who could use the same form to create their request.*

*This functionality can be deprecated for two reasons:*

1. *The \[REDACTED\] implementation was approved. This means there is no longer a need to use the onboarding creation form to request firstName, lastName, and email, as this information is now managed and handled exclusively by Keycloak. Having an API that manages these details is no longer necessary because the onboarding application will not propagate this information to Keycloak.*
2. *DG requested to relax the constraint of having one onboarding request per applicant. When this will be implemented, the organisation name will be the only information distinguishing one onboarding request from another. In other words, the applicant must choose different organisation names for each created onboarding request. Consequently, the organisation name in legal person eIDAS cases can vary and must not be forced to match the organisation name from eIDAS.*

*As a result, a user +will only have to input the organization name and the participant type+ in the onboarding creation form, and their onboarding request will be linked to their Keycloak account.*

---

**As A**

user responsible for onboarding an applicant dataspace participant logged in to the public dataspace onboarding site (APPLICANT), willing to create their onboarding request after an eIDAS login

**I want**

the onboarding request creation API to no longer enforce eIDAS attribute constraints on firstName, lastName, email, and organisation name

**So that**

the onboarding application workflow aligns with the new Keycloak-managed registration flow and remain open to support multiple onboarding requests per applicant with varying organisation names.

**Acceptance Criteria**

1. \[DEPRECATES AC1, AC2 of SIMPL-21602\]\
    **GIVEN** I am logged in using eIDAS\
    **AND** I have not created an onboarding request yet\
    **AND** I have no roles assigned\
    **AND** I have no pending roles request opened \
    **WHEN** I call POST v2/onboardingRequests with my organisation name and participant type\
    **THEN** I receive a 201 created response\
    **AND** the onboarding request is created\
    **AND** my firstName, lastName, and emailAddress fields inside the request are not considered (1)\
    **AND** I am assigned the APPLICANT role
2. \[DEPRECATES AC3 of SIMPL-21602\]\
    **GIVEN** I am logged in using eIDAS\
    **AND** I have not created an onboarding request yet\
    **WHEN** I call POST v2/onboardingRequests\
    **AND** at least one field among participant type and organisation name are missing from the request \
    **THEN** I receive a 400 Bad Request\
    **AND** the message outlines which information is missing
3. \[DEPRECATES AC4 of SIMPL-21602\]\
    **GIVEN** I am logged in using eIDAS\
    **AND** I have not created an onboarding request yet\
    **WHEN** I call POST v2/onboardingRequests\
    **AND** the organisation name does not match the eIDAS identity of the user \
    **THEN** the onboarding request is created with the new organisation name

*(1) They can be deprecated from the API and later on removed.*

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19151 - Onboarding organizations via eIDAS](../README.md) (Epic)

