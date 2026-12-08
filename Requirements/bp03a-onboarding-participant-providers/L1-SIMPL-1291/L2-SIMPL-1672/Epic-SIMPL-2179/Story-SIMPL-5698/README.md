<!--
key: SIMPL-5698
type: Story
summary: "[UI] Applicant dataspace participant creates and submits an onboarding request"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-2179]
created: 2024-10-04
updated: 2026-12-01
-->

# SIMPL-5698 - [UI] Applicant dataspace participant creates and submits an onboarding request

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1291](../../../README.md) (L1) › [SIMPL-1672](../../README.md) (L2) › [SIMPL-2179](../README.md) (Epic) › SIMPL-5698 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

user responsible for onboarding an applicant dataspace participant logged in to the Public Dataspace Onboarding Site (APPLICANT), willing to create an onboarding request

**I want to**

create and submit an onboarding request (Onboarding request - SIMPL - Confluence (simplprogramme.eu)) via a UI that is dynamically filled via the onboarding procedure template (Onboarding procedure template - SIMPL - Confluence (simplprogramme.eu)) related to the applicant participant type

**So that**

I can initiate the onboarding process by having my onboarding request saved/stored on the Public Dataspace Onboarding Site

**Acceptance Criteria:**

1. **Given that the user responsible for onboarding an applicant dataspace participant is logged in to the Public Dataspace Onboarding Site, and the UI for creating an onboarding request is available, when the user selects a participant type, then the UI dynamically fills the onboarding request form with the corresponding onboarding procedure template related to the selected participant type.**
2. **Given that the user responsible for onboarding an applicant dataspace participant is logged in to the Public Dataspace Onboarding Site, and the UI for creating an onboarding request is available, when the user selects a participant type and submits the documents provided by the onboarding procedure template specification, then the onboarding request is successfully created and stored in the Public Dataspace Onboarding Site.**
3. **Given that the user responsible for onboarding an applicant dataspace participant is logged in to the Public Dataspace Onboarding Site, and the UI for creating an onboarding request is available, when the user selects a participant type but does not provide all the required documents specified by the onboarding procedure template for the selected participant type, then the system does not allow to submit the request.**\*\*
4. **Given that the user responsible for onboarding an applicant dataspace participant is logged in to the Public Dataspace Onboarding Site, and the UI for creating an onboarding request is available, when the user submits an onboarding request with all the required documents specified by the onboarding procedure template for the selected participant type, then the UI displays a confirmation message indicating that the onboarding request has been successfully created and submitted.**
5. **Given that the user responsible for onboarding an applicant dataspace participant is logged in to the Public Dataspace Onboarding Site, and the UI for creating an onboarding request is available, when the user selects a participant type but the corresponding onboarding procedure template does not exist or there is an error loading it, then the UI displays a message stating that "No onboarding procedure is defined for the selected participant type at the moment," and the onboarding process is halted, preventing the user from submitting the request.**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2179 - Starting onboarding procedure](../README.md) (Epic)

