<!--
key: SIMPL-6283
type: Story
summary: "[UI] Governance Authority asks for a revision of the onboarding request to the Applicant"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-2205]
created: 2024-10-17
updated: 2026-12-01
-->

# SIMPL-6283 - [UI] Governance Authority asks for a revision of the onboarding request to the Applicant

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1288](../../../README.md) (L1) › [SIMPL-1676](../../README.md) (L2) › [SIMPL-2205](../README.md) (Epic) › SIMPL-6283 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

dataspace governance authority user with the *Tier2 authorization operator (NOTARY)* role viewing the information page of a specific onboarding request with status IN REVIEW, willing to request new documents from the applicant

**I want to**

be able to request a revision of the onboarding request and change the status of the onboarding request to IN PROGRESS

**So that**

the updated status (IN PROGRESS) is shown when displaying the onboarding request (for DS Governance Authority users and for the applicant) and the Applicant immediately realizes that actions have to be taken on their side

**Acceptance Criteria:**

1. **Given that I am a dataspace governance authority user with the NOTARY role, when I am viewing the detailed information page for a specific onboarding request in the onboarding administration dashboard, if the status is IN REVIEW there should be a button "Request Revision".**
2. **Given the presence of the "Request Revision" buttons, when I click on the button, the system should prompt me to confirm the action before proceeding.**
3. **Given that I confirm the action by clicking on the "Request Revision" button the system should process the action and update the status of the request accordingly.**
4. **Given that I have requested a revision, the system should provide clear feedback confirming the action taken and display the updated status of the request on the detailed information page.**
5. **Given that the onboarding request is not in status IN REVIEW, the "Request Revision" button should be visibile but disabled**
6. **Given that the onboarding request is not in status IN REVIEW the NOTARY cannot insert new comments or request for new documents.**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2205 - Requesting for/Providing new resources/documentation to the onboarding requests](../README.md) (Epic)

