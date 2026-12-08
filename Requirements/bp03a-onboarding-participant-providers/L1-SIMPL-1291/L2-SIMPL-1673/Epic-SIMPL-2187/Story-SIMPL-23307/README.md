<!--
key: SIMPL-23307
type: Story
summary: "[API][IMPROVEMENT] Create onboarding request by referencing the onboarding template"
status: DevTeam PBI is ready for Implementation check
priority: Medium
to_integrate: "No"
parents: [SIMPL-2187]
created: 2026-01-21
updated: 2026-12-01
-->

# SIMPL-23307 - [API][IMPROVEMENT] Create onboarding request by referencing the onboarding template

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1291](../../../README.md) (L1) › [SIMPL-1673](../../README.md) (L2) › [SIMPL-2187](../README.md) (Epic) › SIMPL-23307 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **No**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This user story improves SIMPL-21602 by allowing the creation of an onboarding request by passing the onboarding template id.*

*Currently, the onboarding request creation page shows a list of participant types fetched by invoking the GET /participantTypes API. This API returns the list of participant types regardless of the fact that there is an actual onboarding procedure template defined for them. This causes an issue from the User perspective, since they can select a participant type that* does not have a dedicated onboarding template.

*See SIMPL-23302 for a screenshot of the mentioned page.*

---

**As A**

user responsible for onboarding an applicant dataspace participant logged in to the public dataspace onboarding site (APPLICANT), willing to create a new onboarding request

**I want to**

via API, create an onboarding request by linking the onboarding procedure template

**So that**

the request is correctly validated and successfully created against an existing, active onboarding template.

**Acceptance Criteria**

1. **GIVEN** that I am logged in as Applicant\
    **AND** an onboarding procedure template exists\
    **WHEN** I call POST v2/onboardingRequests to create an onboarding request\
    **AND** the request body contains a link to the onboarding procedure template\
    **THEN** I receive a 201 Created response\
    **AND** the onboarding request is created and linked to that template\
    **AND** the participant type field is ignored when a template ID is provided to avoid breaking changes on the API
2. **GIVEN** that I am logged in as Applicant\
    **WHEN** I call POST v2/onboardingRequests to create an onboarding request\
    **AND** the request body contains an invalid onboarding request template ID\
    **THEN** I receive a 400 Bad Request response

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2187 - Onboarding process submission](../README.md) (Epic)

