<!--
key: SIMPL-18235
type: Story
summary: "[API] [IMPROVEMENT] Governance Authority fills application instructions on an onboarding procedure template"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "No"
parents: [SIMPL-2175]
created: 2025-09-11
updated: 2026-12-01
-->

# SIMPL-18235 - [API] [IMPROVEMENT] Governance Authority fills application instructions on an onboarding procedure template

> **Trace:** [BP02A · SIMPL-18783](../../../../README.md) (L0) › [SIMPL-10171](../../../README.md) (L1) › [SIMPL-3995](../../README.md) (L2) › [SIMPL-2175](../README.md) (Epic) › SIMPL-18235 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **No**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*Note for the reviewers: Epic is SIMPL-2175. Not inserted due to lack of Jira permissions.*

*This story is an improvement of \[REDACTED\] and covers a new field "application instructions" to be added to the fields requested upon onboarding procedure template creation and update.*

*Given the new eIDAS rule that is about to be introduced (see \[REDACTED\]) there is the need to help users to understand which documents to upload or which actions to take during their onboarding. This new field, aims to help the GA to outline these instructions and make them visibile to the applicants.*

---

**As A**

Dataspace governance authority user with the *Tier 2 authorization manager (T2IAA_M)* role

**I want to**

via API, be able to add a descriptive, human-readable "application instructions"

**So that**

Applicants can read these instructions during the onboarding process and understand which documents to upload and which rules to follow.

**Acceptance Criteria**

1. **GIVEN** that I am logged in with the *Tier 2 authorization manager (T2IAA_M)* role\
    **WHEN** I send a POST /onboardingProcedureTemplates \
    **AND** the body contains a non-empty field *applicationInstructions*\
    **THEN** the onboarding procedure template is saved with the new information
2. **GIVEN** that I am logged in with the *Tier 2 authorization manager (T2IAA_M)* role\
    **WHEN** I send a POST /onboardingProcedureTemplates\
    **AND** the body contains an empty *applicationInstructions*\
    **THEN** the onboarding procedure template is saved and the applicationInstructions property is empty
3. **GIVEN** that I am logged in with the *Tier 2 authorization manager (T2IAA_M)* role\
    **WHEN** I send a PUT /onboardingProcedureTemplates/{onboardingProcedureTemplateId}\
    **AND** the body contains a non-empty field *applicationInstructions*\
    **THEN** the onboarding procedure template is updated with the new information
4. **GIVEN** that I am logged in with the *Tier 2 authorization manager (T2IAA_M)* role\
    **WHEN** I send a PUT /onboardingProcedureTemplates/{onboardingProcedureTemplateId}\
    **AND** the body contains an empty *applicationInstructions*\
    **THEN** the onboarding procedure template is saved and the applicationInstructions property is emptied
5. **GIVEN** that I am logged in with the *Tier 2 authorization manager (T2IAA_M)* role\
    **WHEN** I send a PUT /onboardingProcedureTemplates/{onboardingProcedureTemplateId}\
    **AND** I provide an invalid request body with applicationInstructions longer than 2000 characters\
    **THEN** the API returns HTTP 400 Bad Request

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2175 - Onboarding Process Governance Framework - resources/documents](../README.md) (Epic)

