<!--
key: SIMPL-31019
type: Story
summary: "[UI] Governance authority deletes an onboarding request"
status: DevTeam PBI is ready for Implementation check
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-31422]
created: 2026-07-31
updated: 2026-12-01
-->

# SIMPL-31019 - [UI] Governance authority deletes an onboarding request

> **Trace:** [SA10 · SIMPL-31414](../../../../README.md) (L0) › [SIMPL-31412](../../../README.md) (L1) › [SIMPL-31413](../../README.md) (L2) › [SIMPL-31422](../README.md) (Epic) › SIMPL-31019 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

user of Dataspace Governance Authority with the Tier 2 authorisation operator role (NOTARY), viewing the details of an onboarding request

**I want to**

via UI, delete an onboarding request that is in APPROVED or REJECTED status

**so that**

I can remove onboarding requests that are no longer needed from the Governance Authority system, without affecting participants already onboarded in the dataspace.

**Acceptance Criteria:**

1. **GIVEN** that I am logged in with the NOTARY role\
    **AND** the onboarding request is in 'APPROVED' or 'REJECTED' status\
    **WHEN** I open the onboarding request details page (identity-provider/onboarding-requests/{onboardingRequestId})\
    **THEN** I see a "Delete" button that is enabled
2. **GIVEN** that I am logged in with the NOTARY role\
    **AND** the onboarding request is in a status other than 'APPROVED' or 'REJECTED' (currently 'IN PROGRESS', 'IN REVIEW', or 'EVALUATING')\
    **WHEN** I open the onboarding request details page (identity-provider/onboarding-requests/{onboardingRequestId})\
    **THEN** I see a "Delete" button that is disabled
3. **GIVEN** that I am logged in with the NOTARY role\
    **AND** the onboarding request is in 'REJECTED' status\
    **WHEN** I click the "Delete" button\
    **THEN** a confirmation modal appears with the message "You are about to delete a rejected onboarding request for the organisation {organizationName}. Do you wish to proceed?"\
    **AND** I am redirected away from the onboarding request details page
4. **GIVEN** that I am logged in with the NOTARY role\
    **AND** the onboarding request is in 'APPROVED' status\
    **WHEN** I click the "Delete" button\
    **THEN** a confirmation modal appears with the message "You are about to delete an onboarding request for an onboarded participant. The onboarding request and all the linked documents will be deleted, but the participant for the organisation {organizationName} will keep operating in the data space.  Do you wish to proceed?"
5. **GIVEN** that the confirmation modal is displayed\
    **WHEN** I confirm the deletion\
    **THEN** the onboarding request and its associated documents are deleted (by invoking the DELETE /onboardingRequests/{onboardingRequestId} API)\
    **AND** I am redirected to the onboarding request list
6. **GIVEN** that the confirmation modal is displayed\
    **WHEN** I cancel or dismiss the modal\
    **THEN** the onboarding request is not deleted\
    **AND** I remain on the onboarding request details page

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-31422 - Governance Authority deletes onboarding requests](../README.md) (Epic)

