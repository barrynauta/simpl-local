<!--
key: SIMPL-4650
type: Story
summary: "[UI] Applicant dataspace participant fill the request of more documents"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-2205]
created: 2024-09-13
updated: 2026-12-01
-->

# SIMPL-4650 - [UI] Applicant dataspace participant fill the request of more documents

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1288](../../../README.md) (L1) › [SIMPL-1676](../../README.md) (L2) › [SIMPL-2205](../README.md) (Epic) › SIMPL-4650 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

user responsible for onboarding an applicant dataspace participant logged in to the Public Dataspace Onboarding Site (APPLICANT), navigating to the onboarding request summary page of a request where a Dataspace Governance Authority user with *Tier2 authorization operator* role requested more documents for an onboarding request

**I want to**

see in the summary page a section that shows the document descriptions and the submission form for those documents

**So that**

I satisfy the Dataspace Governance Authority request and I can continue with the onboarding process

**Acceptance Criteria:**

1. **Given that I am a user responsible for onboarding an applicant dataspace participant, logged in to the Public Dataspace Onboarding Site, navigating to the onboarding request summary page of a request where a Dataspace Governance Authority user with Tier2 authorization operator role requested more documents for an onboarding request, I should see a section on the summary page that shows the document descriptions and the submission form for those documents.**
2. **Given that I am viewing the document descriptions and submission form, I should see a list of the documents requested by the Dataspace Governance Authority user, including the expected mime type and comment for each document.**
3. **Given that I am attempting to upload a document, the system should display only the documents that have the expected mime type, not permitting the upload of an unsupported document.**
4. **Given that I have successfully uploaded a document, the system should display that the document has been successfully uploaded by showing the upload date and the attachment name in the document upload section**
5. **Given that I have uploaded all the required documents, I should be able to submit the documents for review by the Dataspace Governance Authority user.**
6. **Given that I am attempting to upload a document with the correct mime type and something goes wrong during file upload, I should see an error message saying "Error uploading file, try again"**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2205 - Requesting for/Providing new resources/documentation to the onboarding requests](../README.md) (Epic)

