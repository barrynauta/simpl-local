<!--
key: SIMPL-24286
type: Story
summary: "[UI][IMPROVEMENT] Create onboarding request by referencing the onboarding template id"
status: DevTeam PBI is ready for Implementation check
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-2187]
created: 2026-02-20
updated: 2026-12-01
-->

# SIMPL-24286 - [UI][IMPROVEMENT] Create onboarding request by referencing the onboarding template id

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1291](../../../README.md) (L1) › [SIMPL-1673](../../README.md) (L2) › [SIMPL-2187](../README.md) (Epic) › SIMPL-24286 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*Currently, the onboarding request creation page shows a list of participant types fetched by invoking the GET /participantTypes API. This API returns the list of participant types regardless of the fact that there is an actual onboarding procedure template defined for them. This causes an issue from the User perspective, since they can select a participant type that* does not have a dedicated onboarding template.

*See SIMPL-23302 for a screenshot of the mentioned page.*

---

**As A**

user responsible for onboarding an applicant dataspace participant logged in to the public dataspace onboarding site (APPLICANT), willing to create a new onboarding request

**I want to**

via UI, view and select only those participant types that are currently associated with an active onboarding procedure template,

**So that**

I am presented with clear, valid options for the onboarding process and can avoid submission errors caused by selecting unsupported participant types.

**Acceptance Criteria**

1. **GIVEN** that I am logged in as Applicant\
    **AND** no onboarding procedure templates have been defined for any of the participant types\
    **WHEN** I open the page to create an onboarding request\
    **THEN** I see a message stating "The onboarding application has not been configured yet. Please try again later"\
    **AND** the form to create the onboarding request is not shown
2. **GIVEN** that I am logged in as Applicant\
    **AND** an onboarding procedure template has been defined for a participant type\
    **WHEN** I open the page to create an onboarding request\
    **THEN** I see the onboarding request creation form\
    **AND** the list of participant types is derived from the list of onboarding templates (GET /onboardingTemplates)\
    **AND** only the participant type with an active onboarding template is listed in the dedicated form item
3. **GIVEN** that I am logged in as Applicant\
    **WHEN** I click on the button to create the onboarding request\
    **THEN** the onboarding request is created by passing the onboarding template id instead of the participant type id (POST v2/onboardingRequests)

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2187 - Onboarding process submission](../README.md) (Epic)

