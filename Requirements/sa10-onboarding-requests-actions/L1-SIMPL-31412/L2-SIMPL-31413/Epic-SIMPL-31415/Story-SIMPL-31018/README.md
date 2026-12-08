<!--
key: SIMPL-31018
type: Story
summary: "[UI] Applicant deletes an onboarding request"
status: DevTeam PBI is ready for Implementation check
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-31415]
created: 2026-07-31
updated: 2026-12-01
-->

# SIMPL-31018 - [UI] Applicant deletes an onboarding request

> **Trace:** [SA10 · SIMPL-31414](../../../../README.md) (L0) › [SIMPL-31412](../../../README.md) (L1) › [SIMPL-31413](../../README.md) (L2) › [SIMPL-31415](../README.md) (Epic) › SIMPL-31018 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

user of Dataspace Governance Authority with the Applicant role (APPLICANT), viewing the details of an onboarding request

**I want to**

via UI, delete an onboarding request that I own, provided it is not in APPROVED or REJECTED status

**so that**

I can remove onboarding requests I no longer need, while ensuring requests that have already been decided remain unaffected.

**Acceptance Criteria:**

1. **GIVEN** that I am logged in with the APPLICANT role\
    **AND** the onboarding request belongs to me\
    **AND** the onboarding request is in 'IN PROGRESS', 'IN REVIEW', or 'EVALUATING' status (currently, these are the only statuses other than 'APPROVED' and 'REJECTED')\
    **WHEN** I open the onboarding request details page (application/onboarding-requests/{onboardingRequestId}) \
    **THEN** I see a "Delete" button that is enabled
2. **GIVEN** that I am logged in with the APPLICANT role\
    **AND** the onboarding request belongs to me\
    **AND** the onboarding request is in 'APPROVED' or 'REJECTED' status\
    **WHEN** I open the onboarding request details page (application/onboarding-requests/{onboardingRequestId})\
    **THEN** I see a "Delete" button that is disabled
3. **GIVEN** that I am logged in with the APPLICANT role\
    **AND** the onboarding request belongs to me\
    **AND** the onboarding request is in 'IN PROGRESS', 'IN REVIEW', or 'EVALUATING' status\
    **WHEN** I click the "Delete" button\
    **THEN** a confirmation modal appears with the message "You are about to delete this onboarding request for the organisation {organizationName}. The onboarding request and all the linked documents will be deleted. Do you wish to proceed?"
4. **GIVEN** that the confirmation modal is displayed\
    **WHEN** I confirm the deletion\
    **THEN** the onboarding request and its associated documents are deleted (by invoking the DELETE v1/onboardingRequests/{onboardingRequestId} API) **AND** I am redirected to the onboarding request list
5. **GIVEN** that the confirmation modal is displayed\
    **WHEN** I cancel or dismiss the modal\
    **THEN** the onboarding request is not deleted\
    **AND** I remain on the onboarding request details page

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-31415 - Applicant deletes onboarding requests](../README.md) (Epic)

