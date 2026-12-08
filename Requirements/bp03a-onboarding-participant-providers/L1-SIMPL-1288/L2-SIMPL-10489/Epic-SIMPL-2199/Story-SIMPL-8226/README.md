<!--
key: SIMPL-8226
type: Story
summary: "[UI] Governance Authority executes validation rules manually in case of Error"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-2199]
created: 2024-12-04
updated: 2026-12-01
-->

# SIMPL-8226 - [UI] Governance Authority executes validation rules manually in case of Error

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1288](../../../README.md) (L1) › [SIMPL-10489](../../README.md) (L2) › [SIMPL-2199](../README.md) (Epic) › SIMPL-8226 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

dataspace governance authority user with the *Tier2 authorization operator (NOTARY)* role viewing the information page of a specific onboarding request in the IN REVIEW status with some rules in the ERROR status

**I want to**

be able to reprocess the rules in ERROR status

**So that**

I can re-execute the validations and verify the updated status, in case the temporary technical issues that caused the errors have been resolved.

**Acceptance Criteria**

1. **GIVEN I am logged in as Tier2 Authorization Operator (NOTARY) AND the onboarding request is in IN REVIEW status AND some validation rule executions have terminated with an ERROR WHEN I navigate to the Documents tab of an onboarding request THEN I should see a "Retry Failed Rules" and by clicking it I should see that the onboarding request goes back to the EVALUATING status AND the failed rules are "IN PROGRESS"**
2. **GIVEN I am logged in as Tier2 Authorization Operator (NOTARY) AND the onboarding request is in IN REVIEW status AND all the rules have terminated with SUCCESS or FAULT WHEN I navigate to the Documents tab of an onboarding request THEN I should NOT see the "Retry Failed Rules" button** \*`*`
3. **GIVEN I am logged in as Tier2 Authorization Operator (NOTARY) AND the onboarding request is in IN REVIEW status AND there are no rules defined for the onboarding request documents WHEN I navigate to the Documents tab of an onboarding request THEN I should NOT see the "Retry Failed Rules" button** \*`*`

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2199 - Evaluate validation rules upon applicant submission](../README.md) (Epic)

