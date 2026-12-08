<!--
key: SIMPL-24262
type: Story
summary: "[UI][IMPROVEMENT] Allow the deletion of a validation rule even if used in an existing onboarding request"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-24264]
created: 2026-02-19
updated: 2026-12-01
-->

# SIMPL-24262 - [UI][IMPROVEMENT] Allow the deletion of a validation rule even if used in an existing onboarding request

> **Trace:** [BP02A · SIMPL-18783](../../../../README.md) (L0) › [SIMPL-10171](../../../README.md) (L1) › [SIMPL-10173](../../README.md) (L2) › [SIMPL-24264](../README.md) (Epic) › SIMPL-24262 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This story improves SIMPL-11766 by allowing the deletion of a validation rule which is currently used by at least one onboarding request. Even if deleted existing onboarding requests continue to use a snapshot of the rule at the time it was applied (see also SIMPL-24263).*

---

**As A**

dataspace governance authority user with the *Tier 2 authorization manager (T2IAA_M)* role, viewing the rule sections of an onboarding procedure template

**I want**

via UI, to delete an onboarding validation rule

**So that**

I can delete unused rules or disable those that are no longer relevant for future onboarding procedures

**Acceptance Criteria**

1. \[DEPRECATES AC3 of SIMPL-11766\]\*\
    GIVEN\* I am logged in as Tier 2 authorization Manager (T2IAA_M) \*\
    WHEN **I navigate to the Rules tab of an onboarding procedure template in edit mode**\
    AND **a rule has already been linked to an existing onboarding request**\
    WHEN **I click on the trash icon for that rule,**\
    THEN\* a confirmation popup appears asking to confirm the deletion operation\*\
    AND\* the rule is deleted upon confirmation\
    \*\*

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24264 - Governance authority deletes validation rules used in existing onboarding requests](../README.md) (Epic)

