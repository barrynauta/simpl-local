<!--
key: SIMPL-7924
type: Story
summary: "[API] Applicant submits onboarding request with validation rules for review"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-2199]
created: 2024-11-28
updated: 2026-12-01
-->

# SIMPL-7924 - [API] Applicant submits onboarding request with validation rules for review

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1288](../../../README.md) (L1) › [SIMPL-10489](../../README.md) (L2) › [SIMPL-2199](../README.md) (Epic) › SIMPL-7924 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

user responsible for onboarding an applicant dataspace participant logged in to the Public Dataspace Onboarding Site (APPLICANT),

**I want to**

via API, be able to submit the onboarding request with attached validation rules for approval and change the status of an onboarding request from IN PROGRESS to EVALUATING according to the onboarding request state machine diagram  (v2)

**So that**

My onboarding request will be reviewed fully or partially through automated validation.

**Acceptance Criteria**

1. **Given that I am a user responsible for onboarding (APPLICANT), and my newly created onboarding request IS in state IN PROGRESS, and at least one rule is set for one of the uploaded document, WHEN I POST \`/onboardingRequests/{id}/submit\` THEN I should receive an OK response with status 200 OK and the onboarding status is updated to EVALUATING**
2. **Given that I am a user responsible for onboarding (APPLICANT), and my onboarding request IS in state IN PROGRESS, and a document with linked rules is updated WHEN I POST \`/onboardingRequests/{id}/submit\` THEN I should receive an OK response with status 204 No Content and the onboarding status is updated to EVALUATING**
3. **Given that I am a user responsible for onboarding (APPLICANT), and my onboarding request IS NOT in state IN PROGRESS WHEN I POST \`/onboardingRequests/{id}/submit\` THEN I should receive a 400 Bad request error with an "Operation not permitted" error message**
4. **GIVEN that I am a user responsible for onboarding (APPLICANT) AND a disabled validation rule is linked to a document of the onboarding template for my participant type  WHEN I create the onboarding request THEN  the disabled rule is not linked to the onboarding request documents and will not be evaluated during automated document validation**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2199 - Evaluate validation rules upon applicant submission](../README.md) (Epic)

