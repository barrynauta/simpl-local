<!--
key: SIMPL-278
type: Story
summary: "[UI] Onboarding administration dashboard for NOTARY role – requests approval and rejection"
status: Ready for DG Acceptance
priority: High
release: [Minor Release Q3-2024]
parents: [SIMPL-2217]
created: 2024-04-30
updated: 2026-12-01
-->

# SIMPL-278 - [UI] Onboarding administration dashboard for NOTARY role – requests approval and rejection

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1288](../../../README.md) (L1) › [SIMPL-1679](../../README.md) (L2) › [SIMPL-2217](../README.md) (Epic) › SIMPL-278 (Story)
>
> **Story** · 🟢 **Developed**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

dataspace governance authority user with the NOTARY role, in the onboarding administration dashboard, viewing a specific onboarding request information page

**I want to**

approve the onboarding request in the displayed detailed information page by clicking on an approval button or reject it by clicking on a rejection button. I want to be able to confirm my action in both cases, before the status of the onboarding request changes to approve/rejected

**So that**

the updated status is provided when displaying the onboarding request (for DS Governance Authority users and for the applicant)

**Linked Sovereign X US ID:** ARU_US_031 + ARU_US_043

**Acceptance Criteria:**

1. **Given that I am a dataspace governance authority user with the NOTARY role, when I am viewing the detailed information page for a specific onboarding request in the onboarding administration dashboard, there should be two buttons displayed, labeled "Approve" and "Reject".**
2. **Given the presence of the "Approve" and "Reject" buttons, when I click on the "Approve" button, the system should prompt me to confirm the approval action before proceeding.**
3. **Given that I confirm the approval action by clicking on the "Approve" button the system should process the approval of the onboarding request and update the status of the request accordingly.**
4. **Given the presence of the "Approve" and "Reject" buttons, when I click on the "Reject" button, the system should prompt me to confirm the rejection action before proceeding.**
5. **Given that I confirm the rejection action by clicking on the "Reject" button, the system should process the rejection of the onboarding request and update the status of the request accordingly.**
6. **Given that I have either approved or rejected the onboarding request, the system should provide clear feedback confirming the action taken and display the updated status of the request on the detailed information page.**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2217 - Rejecting onboarding request](../README.md) (Epic)

