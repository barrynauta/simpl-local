<!--
key: SIMPL-24176
type: Story
summary: "[API][IMPROVEMENT] Prevent the deletion of a document template linked to an onboarding validation rule"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-24264]
created: 2026-02-18
updated: 2026-12-01
-->

# SIMPL-24176 - [API][IMPROVEMENT] Prevent the deletion of a document template linked to an onboarding validation rule

> **Trace:** [BP02A · SIMPL-18783](../../../../README.md) (L0) › [SIMPL-10171](../../../README.md) (L1) › [SIMPL-10173](../../README.md) (L2) › [SIMPL-24264](../README.md) (Epic) › SIMPL-24176 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This user story improves SIMPL-5114 by introducing an additional validation constraint.*

*Currently, the Onboarding APIs do not have an API to delete a document template from an onboarding procedure template. Any update to an onboarding procedure template happens via a call to the PUT /onboardingProcedureTemplates/{onboardingProcedureTemplateId}.*

---

**As A**

dataspace governance authority user with the *Tier 2 authorization manager* role in the Dataspace Governance Authority

**I want**

the API to update an onboarding procedure template to throw an error when I try to delete a document linked to an onboarding validation rule

**So that**

The template remains consistent by avoiding to have rules that do not reference a document template

**Acceptance Criteria**

1. **GIVEN** that I am authenticated with the T2IAA_M (Tier 2 authorization manager) role\
    **AND** the onboarding procedure template contains a document template\
    **AND** the onboarding procedure template contains a rule that links to the document template\
    **WHEN** I call PUT /onboardingProcedureTemplates/{onboardingProcedureTemplateId} to update the onboarding template content\
    **AND** in the body of the request, the document template is not present \
    **THEN** I receive a 422 error with a message stating that the document cannot be deleted because it is used by an onboarding validation rule

**OpenAPI definition update:** \[https://code.europa.eu/simpl/simpl-open/development/iaa/common/-/blob/feature/SIMPL-24176/simpl-api-iaa/src/main/resources/static/openapi/onboarding-v1.yaml?ref_type=heads#L1055\]

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24264 - Governance authority deletes validation rules used in existing onboarding requests](../README.md) (Epic)

