<!--
key: SIMPL-4699
type: Story
summary: "[UI] Applicant dataspace participant see rejection cause in the reject onboarding request"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-2189]
created: 2024-09-16
updated: 2026-12-01
-->

# SIMPL-4699 - [UI] Applicant dataspace participant see rejection cause in the reject onboarding request

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1288](../../../README.md) (L1) › [SIMPL-1674](../../README.md) (L2) › [SIMPL-2189](../README.md) (Epic) › SIMPL-4699 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This story improves the way how onboarding request rejection is displayed to the applicant dataspace participant. Related to SIMPL-266*

**As A**

user responsible for onboarding an applicant dataspace participant logged in to the Public Dataspace Onboarding Site (APPLICANT), navigating to the rejected onboarding request summary page

**I want to**

see the onboarding request rejected where I can see the rejection cause

**So that**

I know why the onboarding request is rejected

**Acceptance Criteria:**

1. **Given that I am a user responsible for onboarding an applicant dataspace participant, logged in to the Public Dataspace Onboarding Site, navigating to the rejected onboarding request summary page, I should see the onboarding request status as "Rejected".**
2. **Given that I am a user responsible for onboarding an applicant dataspace participant, viewing the rejected onboarding request summary page, I should see a section displaying the rejection cause written by the dataspace governance authority user.**
3. **Given that I am a user responsible for onboarding an applicant dataspace participant, viewing the rejected onboarding request summary page, the rejection cause section should also display the timestamp and username of the dataspace governance authority user who rejected the onboarding request.**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2189 - Applicant reviews onboarding request details](../README.md) (Epic)

