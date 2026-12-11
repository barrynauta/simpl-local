<!--
key: SIMPL-24264
type: Epic
summary: Governance authority deletes validation rules used in existing onboarding requests
status: Defined
priority: Low
epic_name: Governance authority deletes validation rules used in existing onboarding requests
requirement_type: [Functional]
business_process: ["3_Onboarding_of_a_new_Dataspace_Participant_(TI,TII)"]
parents: [SIMPL-10173]
children: [SIMPL-18911, SIMPL-24176, SIMPL-24262, SIMPL-24263]
created: 2026-02-19
updated: 2026-12-01
-->

# SIMPL-24264 - Governance authority deletes validation rules used in existing onboarding requests

> **Trace:** [BP02A · SIMPL-18783](../../../README.md) (L0) › [SIMPL-10171](../../README.md) (L1) › [SIMPL-10173](../README.md) (L2) › SIMPL-24264 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **3_Onboarding_of_a_new_Dataspace_Participant\_(TI,TII)**
>
> Epic Name: **Governance authority deletes validation rules used in existing onboarding requests**

<!-- field: description -->
## Description

*This epics improves SIMPL-12326, by allowing the deletion of validation rules even if they are linked to an onboarding request.*

---

**As A**

dataspace governance authority user

**I want**

to delete document validation rules even when they are linked to onboarding requests

**So that**

I can delete rules that are no longer relevant for future onboarding procedures, by also preserving a snapshot of them to be used for past onboarding requests

**Acceptance Criteria**

1. \[Deprecates AC1 of SIMPL-12326\]\
    **GIVEN** that I have defined a validation rule for an onboarding procedure template\
    **WHEN** I issue a delete request \*\*\
    **THEN** the rule is permanently deleted from the onboarding procedure template\
    **AND** existing onboarding requests continue to use a snapshot of the rule at the time it was applied

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-10173 - Configure a ruleset for the automatic validation of onboarding request documents](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-18911 - \[UI\]\[IMPROVEMENT\] Prevent the deletion of a document template linked to an onboarding validation rule](Story-SIMPL-18911/README.md) (Story)
- 🔗 [SIMPL-24176 - \[API\]\[IMPROVEMENT\] Prevent the deletion of a document template linked to an onboarding validation rule](Story-SIMPL-24176/README.md) (Story)
- 🔗 [SIMPL-24262 - \[UI\]\[IMPROVEMENT\] Allow the deletion of a validation rule even if used in an existing onboarding request](Story-SIMPL-24262/README.md) (Story)
- 🔗 [SIMPL-24263 - \[API\]\[IMPROVEMENT\] Allow the deletion of a validation rule even if used in an existing onboarding request](Story-SIMPL-24263/README.md) (Story)

