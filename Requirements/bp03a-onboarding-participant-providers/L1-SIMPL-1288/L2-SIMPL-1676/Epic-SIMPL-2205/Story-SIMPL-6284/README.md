<!--
key: SIMPL-6284
type: Story
summary: "[UI] Applicant submits onboarding request for review"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-2205]
created: 2024-10-17
updated: 2026-12-01
-->

# SIMPL-6284 - [UI] Applicant submits onboarding request for review

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1288](../../../README.md) (L1) › [SIMPL-1676](../../README.md) (L2) › [SIMPL-2205](../README.md) (Epic) › SIMPL-6284 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

user responsible for onboarding an applicant dataspace participant logged in to the Public Dataspace Onboarding Site (APPLICANT), navigating to the onboarding request summary page in state IN PROGRESS

**I want to**

be able to submit an onboarding request for approval after having uploaded the mandatory documents

**So that**

the request transitions to the IN REVIEW state and the Governance Authority NOTARY knows that a review session can start

**Acceptance Criteria:**

1. **Given that I am a user responsible for onboarding an applicant dataspace participant, logged in to the Public Dataspace Onboarding Site with role APPLICANT, navigating to the onboarding request summary page of a request, if the status of the request is IN PROGRESS there should be a button "Submit".**
2. **Given the presence of the "Submit" button, when I click on the button, the system should prompt me to confirm the action before proceeding.**
3. **Given that I confirm the action by clicking on the "Submit" button the system should process the action and update the status of the request accordingly (from IN PROGRESS to IN REVIEW).**
4. **Given that I have submitted the onboarding request, the system should provide clear feedback confirming the action taken and display the updated status of the request on the detailed information page.**
5. **Given that the onboarding request does not contain all mandatory documents, the "Submit" button should be visibile but disabled**
6. **Given that I am logged in to the Public Dataspace Onboarding Site as a user responsible for onboarding (APPLICANT), and the onboarding request is IN PROGRESS I should see the expiration date of the request and recognize that I need to submit the request to the Governance authority to initiate the review process.** \*\*
7. **Given that the onboarding request is not in status IN PROGRESS, the "Submit" button should be visibile but disabled, so that I cannot submit a request while the status is IN REVIEW, APPROVED or REJECTED.**
8. **Given that the onboarding request is not in status IN PROGRESS, the sections to add comments, to submit new documents should be disabled so that I cannot add new resource while the request is IN REVIEW, APPROVED or REJECTED.**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2205 - Requesting for/Providing new resources/documentation to the onboarding requests](../README.md) (Epic)

