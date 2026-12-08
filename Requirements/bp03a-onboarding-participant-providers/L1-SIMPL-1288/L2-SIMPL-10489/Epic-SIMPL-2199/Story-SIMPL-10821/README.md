<!--
key: SIMPL-10821
type: Story
summary: "[API] Applicant submits onboarding request without validation rules for review"
status: Ready for DG Acceptance
priority: Low
impact_on: Business
to_integrate: "Yes"
parents: [SIMPL-2199]
created: 2025-02-28
updated: 2026-12-01
-->

# SIMPL-10821 - [API] Applicant submits onboarding request without validation rules for review

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1288](../../../README.md) (L1) › [SIMPL-10489](../../README.md) (L2) › [SIMPL-2199](../README.md) (Epic) › SIMPL-10821 (Story)
>
> **Story** · 🟢 **Developed** · Impact on: **Business** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*Note: This story replaces SIMPL-6275 by emphasizing that the submission behaviour varies depending on whether rules are defined. The scenario describing the behaviour when rules are defined is detailed in SIMPL-7924.*

---

**As A**

user responsible for onboarding an applicant dataspace participant logged in to the Public Dataspace Onboarding Site (APPLICANT),

**I want to**

via API, be able to submit the onboarding request without attached validation rules for approval and change the status of an onboarding request from IN PROGRESS to IN REVIEW according to the onboarding request state machine diagram  (v2)

**So that**

My onboarding request will be reviewed manually by the NOTARY

**Acceptance Criteria**

1. **Given that I am a user responsible for onboarding (APPLICANT), and my newly created onboarding request IS in state IN PROGRESS, and no rules are set for onboarding request documents, WHEN I POST \`/onboardingRequests/{id}/submit\` THEN I should receive an OK response with status 204 No Content and the onboarding status is updated to IN REVIEW**
2. **Given that I am a user responsible for onboarding (APPLICANT), and my onboarding request IS NOT in state IN PROGRESS WHEN I POST \`/onboardingRequests/{id}/submit\` THEN I should receive a 400 Bad request error with an "Operation not permitted" error message**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2199 - Evaluate validation rules upon applicant submission](../README.md) (Epic)

