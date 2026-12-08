<!--
key: SIMPL-24271
type: Story
summary: "[UI][IMPROVEMENT] Avoid to prefill organisation name on onboarding creation page"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-24291]
created: 2026-02-20
updated: 2026-12-01
-->

# SIMPL-24271 - [UI][IMPROVEMENT] Avoid to prefill organisation name on onboarding creation page

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1291](../../../README.md) (L1) › [SIMPL-1673](../../README.md) (L2) › [SIMPL-24291](../README.md) (Epic) › SIMPL-24271 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

- Initially we designed the onboarding application form to contain prefilled first name, last name, email and organisation name (SIMPL-20636, SIMPL-21608)
- By moving the entire user registration to Keycloak, we removed the first name, last name and email from the form (SIMPL-23302) and removed the validations that forced the onboarding request creation to be aligned with the user session data (SIMPL-22924)

*This story deprecates the API described in SIMPL-21608:*

- *Since the applicant can have multiple onboarding requests and these can be differentiated only by the company name, the onboarding request form will no longer have the organisation name prepopulated*
- *Since the organisation name is the only prepopulated field left in the onboarding creation form, the API that helps to prepopulate the data will be deprecated and not used anymore*

---

**As an**

applicant authenticated via eIDAS

**I want to**

manually enter the organisation name for my onboarding request

**So that**

I can onboard organisations different from my eIDAS identity organisation

**Acceptance Criteria**

1. \[DEPRECATES AC6 of SIMPL-21608\]\
    **GIVEN** that I am a user wanting to create a new onboarding request on behalf of my organisation\
    **WHEN** I open the page to create an onboarding request\
    **THEN** the GET v1/user/onboardingData is NOT invoked (SIMPL-20636)\
    **AND** the onboarding creation form is NOT populated with the data coming from the API\
    **AND** the organisation name must be inserted manually by the applicant

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24291 - Applicant creates multiple onboarding requests](../README.md) (Epic)

