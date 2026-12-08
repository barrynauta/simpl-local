<!--
key: SIMPL-20517
type: Story
summary: "[UI][IMPROVEMENT] Governance Authority Manages document template types on onboarding procedure templates"
status: Ready for DG Acceptance
priority: Medium
impact_on: Business
to_integrate: "Yes"
parents: [SIMPL-2175]
created: 2025-11-10
updated: 2026-12-01
-->

# SIMPL-20517 - [UI][IMPROVEMENT] Governance Authority Manages document template types on onboarding procedure templates

> **Trace:** [BP02A · SIMPL-18783](../../../../README.md) (L0) › [SIMPL-10171](../../../README.md) (L1) › [SIMPL-3995](../../README.md) (L2) › [SIMPL-2175](../README.md) (Epic) › SIMPL-20517 (Story)
>
> **Story** · 🟢 **Developed** · Impact on: **Business** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*Epic for this US is SIMPL-2175. Reviewers to update it due to lack of permissions by the Author.*

*This User Story improves SIMPL-4747 by introducing the concept of **type** into the UI of the onboarding procedure templates. Given the introduction of the eIDAS document in SIMPL-20516, there is a need to disambiguate between the current available documents that can be uploaded by users (document type UPLOAD), and the eIDAS documents that are fetched by the onboarding application (EIDAS_REMOTE_FETCH) without requiring the user to upload them.*

*The add document button will open a dropdown list instead of directly showing the document template creation form (see attached image).*

---

**As A**

Dataspace governance authority user with the *Tier 2 authorization manager (T2IAA_M)* role, viewing details of an onboarding procedure template

**I want**

via a UI, to choose the document template type before adding it to the onboarding procedure template

**So that**

I can eventually handle multiple documents types within an onboarding procedure template, depending on which features are enabled in the deployment configuration of the onboarding component ^(1)^

**Acceptance Criteria**

1. **GIVEN** that I am authenticated with the T2IAA_M role\
    **WHEN** I click on the "Edit Documents" and then the "Add Documents" button\
    **THEN** I see a dropdown list that contains at least the default item "User Upload"

*^(1)^ At the moment, only UPLOAD (always enabled) and EIDAS_REMOTE_FETCH (enabled only if the feature is enabled at deployment time) are allowed as document types. Please refer to the Onboarding OpenAPI definition for the list of valid document template type values. More document types may be added in the future.*

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2175 - Onboarding Process Governance Framework - resources/documents](../README.md) (Epic)

