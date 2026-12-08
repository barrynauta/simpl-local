<!--
key: SIMPL-12326
type: Epic
summary: Governance authority deletes a validation rule
status: Defined
priority: Low
epic_name: Governance authority deletes a validation rule
requirement_type: [Functional]
business_process: [2_Setup_of_ID/Trust_Catalogues_and_Vocabulary]
parents: [SIMPL-10173]
children: [SIMPL-11766, SIMPL-11767]
created: 2025-04-15
updated: 2026-12-01
-->

# SIMPL-12326 - Governance authority deletes a validation rule

> **Trace:** [BP02A · SIMPL-18783](../../../README.md) (L0) › [SIMPL-10171](../../README.md) (L1) › [SIMPL-10173](../README.md) (L2) › SIMPL-12326 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **2_Setup_of_ID/Trust_Catalogues_and_Vocabulary**
>
> Epic Name: **Governance authority deletes a validation rule**

<!-- field: description -->
## Description

**As A**

dataspace governance authority user with the *Tier 2 authorization manager (T2IAA_M)* role

**I want**

to delete or disable document validation rules

**So that**

I can prevent using rules that are no longer relevant for future onboarding procedures

**Acceptance Criteria**

1. **GIVEN** that I have defined a validation rule for an onboarding procedure template, and the rule has never been evaluated and is not linked to any onboarding request **WHEN** I issue a delete request **THEN** the rule is permanently deleted from the onboarding procedure template.
2. **GIVEN** that I have defined a validation rule for an onboarding procedure template, and the rule has been previously evaluated or is linked to one or more existing onboarding requests **WHEN** I issue a delete request **THEN** the deletion of the rule is rejected.
3. **GIVEN** that I have defined a validation rule for an onboarding procedure template, and the rule is linked to at least one onboarding request **WHEN** I attempt to delete the rule **THEN** the system guides me to disable the rule instead, preventing its deletion

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-10173 - Configure a ruleset for the automatic validation of onboarding request documents](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-11766 - \[UI\] Governance Authority deletes a validation rule](Story-SIMPL-11766/README.md) (Story)
- 🔗 [SIMPL-11767 - \[API\] Governance Authority deletes a validation rule](Story-SIMPL-11767/README.md) (Story)

