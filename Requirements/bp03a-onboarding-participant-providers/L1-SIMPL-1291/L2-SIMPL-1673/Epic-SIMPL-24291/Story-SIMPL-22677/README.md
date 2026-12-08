<!--
key: SIMPL-22677
type: Story
summary: "[API][IMPROVEMENT] Applicant to manage multiple onboarding requests"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "No"
parents: [SIMPL-24291]
created: 2025-12-30
updated: 2026-12-01
-->

# SIMPL-22677 - [API][IMPROVEMENT] Applicant to manage multiple onboarding requests

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1291](../../../README.md) (L1) › [SIMPL-1673](../../README.md) (L2) › [SIMPL-24291](../README.md) (Epic) › SIMPL-22677 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **No**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This story improves  SIMPL-22684 and SIMPL-21608 and allows multiple onboarding requests to be created per applicant*

---

**As A**

user responsible for onboarding an applicant dataspace participant logged in to the public dataspace onboarding site (APPLICANT), willing to create a new onboarding request

**I want to**

via API, create multiple onboarding requests with the same account

**So that**

I can manage multiple onboarding requests and onboard multiple participants on behalf of my company

**Acceptance Criteria**

1. \[DEPRECATES AC5 of SIMPL-21602 and AC3 of SIMPL-22686\]\
    **GIVEN** I have registered using the Keycloak registration form\
    **AND** I have already created at least one onboarding request\
    **WHEN** I call POST v2/onboardingRequests with my organisation name and participant type\
    **AND** the organisation name in the request does not match (case insensitive) any of the organisation names used for my other onboarding requests\
    **THEN** I receive a 201 created response\
    **AND** the onboarding request is added to the list of my onboarding requests
2. **GIVEN** I have registered using the Keycloak registration form\
    **AND** I have already created at least one onboarding request\
    **WHEN** I call POST v2/onboardingRequests with my organisation name and participant type\
    **AND** the organisation name in the request matches (case insensitive) one of the organisation names used for my other onboarding requests\
    **THEN** I receive a 409 Conflict\
    **AND** the response contains a message saying that it is not possible to create multiple onboarding requests with the same organisation name

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24291 - Applicant creates multiple onboarding requests](../README.md) (Epic)

