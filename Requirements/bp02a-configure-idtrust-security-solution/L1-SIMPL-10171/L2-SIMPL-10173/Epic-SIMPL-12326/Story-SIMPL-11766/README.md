<!--
key: SIMPL-11766
type: Story
summary: "[UI] Governance Authority deletes a validation rule"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-12326]
created: 2025-03-28
updated: 2026-12-01
-->

# SIMPL-11766 - [UI] Governance Authority deletes a validation rule

> **Trace:** [BP02A · SIMPL-18783](../../../../README.md) (L0) › [SIMPL-10171](../../../README.md) (L1) › [SIMPL-10173](../../README.md) (L2) › [SIMPL-12326](../README.md) (Epic) › SIMPL-11766 (Story)
>
> **Story** · 🟢 **Developed**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

dataspace governance authority user with the *Tier 2 authorization manager (T2IAA_M)* role, viewing the rule sections of an onboarding procedure template

**I want**

via UI, to delete or disable document validation rules

**So that**

I can delete unused rules or disable those that are no longer relevant for future onboarding procedures

**Acceptance Criteria**

1. **GIVEN** I am logged in as Tier 2 authorization Manager (T2IAA_M) **AND** I navigate to the read-only screen of an onboarding procedure template **WHEN** the Rules tab is opened, **THEN** I should see a toggle button that allows me to hide or show the disabled rules, along with a count of the disabled rules
2. **GIVEN** I am logged in as Tier 2 authorization Manager (T2IAA_M) **WHEN** I navigate to the Rules tab of an onboarding procedure template **AND** I click on the "Edit Rules" button, **THEN** I should see a trash icon next to each validation rule
3. **GIVEN** I am logged in as Tier 2 authorization Manager (T2IAA_M) **WHEN** I navigate to the Rules tab of an onboarding procedure template in edit mode **AND** a rule has already been linked to an existing onboarding request **WHEN** I hover or click over the trash icon for that rule, **THEN** a message is displayed stating that the rule cannot be deleted because it is linked to an existing onboarding request **AND** the trash icon is shown as disabled **AND** the user is invited to disable the rule if needed
4. **GIVEN** I am logged in as Tier 2 authorization Manager (T2IAA_M) **WHEN** I navigate to the Rules tab of an onboarding procedure template in edit mode **AND** a rule has never been linked to an onboarding request linked to the template **AND** I click on the trash icon for that rule, **THEN** a confirmation popup appears asking to confirm the deletion operation

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-12326 - Governance authority deletes a validation rule](../README.md) (Epic)

