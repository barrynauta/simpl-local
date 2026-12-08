<!--
key: SIMPL-13257
type: Story
summary: "[UI] [IMPROVEMENT] Ensure applicant understands new documents can be uploaded after notary revision request"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [Onboarding]
parents: [SIMPL-2205]
created: 2025-05-14
updated: 2026-12-01
-->

# SIMPL-13257 - [UI] [IMPROVEMENT] Ensure applicant understands new documents can be uploaded after notary revision request

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1288](../../../README.md) (L1) › [SIMPL-1676](../../README.md) (L2) › [SIMPL-2205](../README.md) (Epic) › SIMPL-13257 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This is a minor UI improvement that will help the Applicant to better understand when the actual upload of a new document is requested. It involves only some UI label changes. The description of the onboarding request statuses can be found here*

\[REDACTED\]

---

**As A**

user responsible for onboarding an applicant dataspace participant, viewing the onboarding request page of an onboarding request in the *IN REVIEW* status

**I want to**

via the UI, see a message stating that I will be able to upload the document only once the revision is explicitly requested by the reviewers

**So that**

I immediately understand that I cannot take action until the reviewers have completed the onboarding request review.

**Acceptance Criteria**

1. **GIVEN** the notary has requested an additional document on an onboarding request\
    **AND** the onboarding request is still in the IN REVIEW status\
    **WHEN** I open the page showing the onboarding request containing the additional document request\
    **THEN** I should see a message stating that I will be able to upload the document only after the review has completed
2. **GIVEN** the notary has requested an additional document on an onboarding request\
    **AND** the onboarding request is in the IN PROGRESS status\
    **WHEN** I open the page showing the onboarding request containing the additional document request\
    **THEN** I will not see any message and will be able to upload the new document

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2205 - Requesting for/Providing new resources/documentation to the onboarding requests](../README.md) (Epic)

