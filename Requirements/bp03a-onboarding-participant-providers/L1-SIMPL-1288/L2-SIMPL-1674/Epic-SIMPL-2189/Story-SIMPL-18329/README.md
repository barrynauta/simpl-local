<!--
key: SIMPL-18329
type: Story
summary: "[UI] [IMPROVEMENT] Applicant reads application instructions on an onboarding request"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-2189]
created: 2025-09-12
updated: 2026-12-01
-->

# SIMPL-18329 - [UI] [IMPROVEMENT] Applicant reads application instructions on an onboarding request

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1288](../../../README.md) (L1) › [SIMPL-1674](../../README.md) (L2) › [SIMPL-2189](../README.md) (Epic) › SIMPL-18329 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This story changes the onboarding request status summary page described in SIMPL-4637 by adding a new field that helps the Applicant to better understand the actions to be taken on an onboarding request.*

*Given the new eIDAS rule that is about to be introduced (see \[REDACTED\]) there is the need to help users to understand which documents to upload or which actions to take during their onboarding. This new field, aims to help the GA to outline these instructions and make them visibile to the applicants. This could also help the users to understand which documents need to be uploaded in complex scenario where composite rule structure is not immediately visible.*

---

**As A**

user responsible for onboarding an applicant dataspace participant logged in to the Public Dataspace Onboarding Site (APPLICANT), navigating to the onboarding request summary

**I want to**

via UI, be able to read the "application instructions" linked to the onboarding procedure template of my onboarding request

**So that**

I can consult these instructions during the onboarding process and understand which documents to upload and which rules to follow.

**Acceptance Criteria**

1. **GIVEN** that I am logged in with the *APPLICANT* role\
    **WHEN** I open the Onboarding Request page\
    **AND** the onboarding instructions are filled in the related onboarding procedure template\
    **THEN** these onboarding instructions are displayed\

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2189 - Applicant reviews onboarding request details](../README.md) (Epic)

