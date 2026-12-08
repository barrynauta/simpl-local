<!--
key: SIMPL-6362
type: Story
summary: "[API] Governance Authority executes validation rules manually in case of Error"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-2199]
created: 2024-10-18
updated: 2026-12-01
-->

# SIMPL-6362 - [API] Governance Authority executes validation rules manually in case of Error

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1288](../../../README.md) (L1) › [SIMPL-10489](../../README.md) (L2) › [SIMPL-2199](../README.md) (Epic) › SIMPL-6362 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

dataspace governance authority user with the *Tier2 authorization operator (NOTARY)* role

**I want to**

Via API, be able to retry the evaluation of the rules in ERROR state when the onboarding request is in the IN REVIEW state

**So that**

The onboarding request goes back to the EVALUATING status and some errors that may have been temporary will disappear and the rules complete with FAULT or SUCCESS status

**Acceptance Criteria**

1. **Given that I am a dataspace governance authority user with the *Tier2 authorization operator (NOTARY)* role viewing and the onboarding request is IN REVIEW and there are some rules in ERROR state WHEN I POST /onboardingRequests/{id}/evaluateFaultRules THEN I receive a 204 No content response and the Onboarding Request status becomes EVALUATING**
2. **Given that I am a dataspace governance authority user with the Tier2 authorization operator (NOTARY) role, and the onboarding request is in IN REVIEW state, and there are no validation rule executions in ERROR (FAULT) state, when I POST /onboardingRequests/{id}/evaluateFaultRules then I receive a 400 Bad Request response, and the response contains the error message "Validation rule executions in FAULT status not found"**\*\*

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2199 - Evaluate validation rules upon applicant submission](../README.md) (Epic)

