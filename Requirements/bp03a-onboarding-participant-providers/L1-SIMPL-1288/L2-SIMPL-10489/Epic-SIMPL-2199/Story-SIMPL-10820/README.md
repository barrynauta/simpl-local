<!--
key: SIMPL-10820
type: Story
summary: "[API] Applicant re-submits onboarding request with validation rules for review"
status: Ready for DG Acceptance
priority: Low
impact_on: Business
to_integrate: "Yes"
parents: [SIMPL-2199]
created: 2025-02-28
updated: 2026-12-01
-->

# SIMPL-10820 - [API] Applicant re-submits onboarding request with validation rules for review

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1288](../../../README.md) (L1) › [SIMPL-10489](../../README.md) (L2) › [SIMPL-2199](../README.md) (Epic) › SIMPL-10820 (Story)
>
> **Story** · 🟢 **Developed** · Impact on: **Business** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

user responsible for onboarding an applicant dataspace participant logged in to the Public Dataspace Onboarding Site (APPLICANT),

**I want to**

via API, be able to submit again an onboarding request with validation rules that have been automatically rejected by the rule evaluator or manually rejected by the NOTARY and change the status of an onboarding request from IN PROGRESS to EVALUATING or IN REVIEW according to the onboarding request state machine diagram  (v2)

**So that**

My onboarding request will again be reviewed fully or partially through automated validation.

**Acceptance Criteria**

1. **Given that I am a user responsible for onboarding (APPLICANT), and my onboarding request IS in state IN PROGRESS after a rejection, and a document with linked rules is updated WHEN I POST \`/onboardingRequests/{id}/submit\` THEN I should receive an OK response with status 204 No Content and the onboarding status is updated to EVALUATING**
2. **Given that I am a user responsible for onboarding (APPLICANT), and my onboarding request IS in state IN PROGRESS after a rejection, and at least one document has completed the rule validation with ERROR or FAULT outcome WHEN I POST \`/onboardingRequests/{id}/submit\` THEN I SHOULD receive an OK response with status 204 No Content and the onboarding status is updated to EVALUATING**
3. **Given that I am a user responsible for onboarding (APPLICANT), and my onboarding request IS in state IN PROGRESS after a rejection, and all uploaded documents have completed the rule validation with SUCCESS outcome, and no document is updated WHEN I POST \`/onboardingRequests/{id}/submit\` THEN I SHOULD receive an OK response with status 204 No Content and the onboarding status is updated to IN REVIEW**
4. **Given that I am a user responsible for onboarding (APPLICANT), and my onboarding request IS NOT in state IN PROGRESS WHEN I POST \`/onboardingRequests/{id}/submit\` THEN I should receive a 400 Bad request error with an "Operation not permitted" error message**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2199 - Evaluate validation rules upon applicant submission](../README.md) (Epic)

