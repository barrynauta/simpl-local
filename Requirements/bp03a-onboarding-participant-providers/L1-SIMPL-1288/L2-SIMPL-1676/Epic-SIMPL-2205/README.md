<!--
key: SIMPL-2205
type: Epic
summary: Requesting for/Providing new resources/documentation to the onboarding requests
status: Internal QA check
priority: Low
epic_name: Requesting for/Providing new resources/documentation to the onboarding requests
requirement_type: [Functional]
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-1676]
children: [SIMPL-4649, SIMPL-4650, SIMPL-5190, SIMPL-5193, SIMPL-6270, SIMPL-6273, SIMPL-6275, SIMPL-6283, SIMPL-6284, SIMPL-13256, SIMPL-13257]
created: 2024-07-04
updated: 2026-12-01
-->

# SIMPL-2205 - Requesting for/Providing new resources/documentation to the onboarding requests

> **Trace:** [BP03A · SIMPL-10765](../../../README.md) (L0) › [SIMPL-1288](../../README.md) (L1) › [SIMPL-1676](../README.md) (L2) › SIMPL-2205 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **Requesting for/Providing new resources/documentation to the onboarding requests**

<!-- field: description -->
## Description

**As a**

Dataspace governance authority or an Applicant Participant

**I want to**

via a UI or an API, request for/ provide new resources/documentation,

**So that**

Both Dataspace governance authority and Applicant participant are warned and the onboarding process can be facilitated.

**Acceptance Criteria**

- **Given an onboarding request in progress, when the Dataspace Governance Authority requests additional documents, then the system records the request and notifies the applicant participant.**
- **Given an onboarding request that requires additional documents, when the applicant participant uploads a document, then the document is attached to the request and marked as "provided."**
- **Given a request for additional documents, when the applicant participant accesses the UI, then they see the pending document request and can upload the required files.**
- **Given an onboarding request in review, when the Dataspace Governance Authority identifies missing documentation, then they can request additional documents through the UI, and the request is logged.**
- **Given an onboarding request, when it progresses through different states (e.g., NEW → IN REVIEW → APPROVED), then the API enforces valid transitions and prevents invalid state changes.**
- **Given an applicant participant with a completed onboarding request, when they submit it for review, then the request moves to the "IN REVIEW" state, and the Dataspace Governance Authority is notified.**
- **Given an applicant participant who has filled out all required fields, when they click "Submit for Review", then the UI confirms submission and displays the request as "IN REVIEW."**
- **Given an onboarding request under review, when the Dataspace Governance Authority requires revisions, then the system updates the request status to "REVISION REQUESTED" and notifies the applicant.**
- **Given an onboarding request under review, when the Dataspace Governance Authority finds inconsistencies, then they can request revisions through the UI, and the applicant is notified.**
- **Given an onboarding request submitted for review, when the applicant or governance authority accesses the UI, then they see the request marked as "IN REVIEW" with relevant details.**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-1676 - Onboarding requests - verification support](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-4649 - \[UI\] Dataspace Governace Authority request more documents for an onboarding request](Story-SIMPL-4649/README.md) (Story)
- 🔗 [SIMPL-4650 - \[UI\] Applicant dataspace participant fill the request of more documents](Story-SIMPL-4650/README.md) (Story)
- 🔗 [SIMPL-5190 - \[API\] Dataspace Governance Authority requests additional documents for an onboarding request](Story-SIMPL-5190/README.md) (Story)
- 🔗 [SIMPL-5193 - \[API\] Applicant dataspace participant adds document](Story-SIMPL-5193/README.md) (Story)
- 🔗 [SIMPL-6270 - \[API\] Governance Authority requests a revision of the onboarding request to the Applicant](Story-SIMPL-6270/README.md) (Story)
- 🔗 [SIMPL-6273 - \[API\] Manage the Onboarding Request states as a state machine](Story-SIMPL-6273/README.md) (Story)
- 🔗 [SIMPL-6275 - \[API\] Applicant submits onboarding request for review](Story-SIMPL-6275/README.md) (Story)
- 🔗 [SIMPL-6283 - \[UI\] Governance Authority asks for a revision of the onboarding request to the Applicant](Story-SIMPL-6283/README.md) (Story)
- 🔗 [SIMPL-6284 - \[UI\] Applicant submits onboarding request for review](Story-SIMPL-6284/README.md) (Story)
- 🔗 [SIMPL-13256 - \[UI\] \[IMPROVEMENT\] Ensure notary understands finalization step to request applicant revision of an onboarding request](Story-SIMPL-13256/README.md) (Story)
- 🔗 [SIMPL-13257 - \[UI\] \[IMPROVEMENT\] Ensure applicant understands new documents can be uploaded after notary revision request](Story-SIMPL-13257/README.md) (Story)

