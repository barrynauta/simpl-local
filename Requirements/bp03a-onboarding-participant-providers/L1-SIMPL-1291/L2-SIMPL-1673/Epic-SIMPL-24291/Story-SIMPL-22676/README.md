<!--
key: SIMPL-22676
type: Story
summary: "[UI][IMPROVEMENT] Applicant to manage multiple onboarding requests"
status: DevTeam PBI is ready for Implementation check
priority: Medium
to_integrate: "Yes"
components: [Onboarding]
parents: [SIMPL-24291]
created: 2025-12-30
updated: 2026-12-01
-->

# SIMPL-22676 - [UI][IMPROVEMENT] Applicant to manage multiple onboarding requests

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1291](../../../README.md) (L1) › [SIMPL-1673](../../README.md) (L2) › [SIMPL-24291](../README.md) (Epic) › SIMPL-22676 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This story improves SIMPL-22684 and SIMPL-21608 and allows multiple onboarding requests to be created per applicant.*

---

**As A**

user responsible for onboarding an applicant dataspace participant logged in to the public dataspace onboarding site (APPLICANT), navigating to the public onboarding page (/onboarding/application/info)

**I want to**

via UI, create multiple onboarding requests with the same account

**So that**

I can manage multiple onboarding requests and onboard multiple participants on behalf of my company

**Acceptance Criteria**

1. **GIVEN** that I am a user wanting to create a new onboarding request on behalf of my organisation\
    **AND** I have not created onboarding requests in the past\
    **WHEN** I click on the Access Onboarding Portal in the Onboarding home page (onboarding/application/info)\
    **AND** I login using my account\
    **THEN** I am redirected to the onboarding request list page (*/onboarding/application/onboarding-requests)*\
    **AND** I see a message stating "There are no onboarding requests currently available for this profile. To start a request click the button below and fill in the required info."\
    **AND** I see a button to create my first onboarding request
2. **GIVEN** that I am a user wanting to create a new onboarding request on behalf of my organisation\
    **AND** I have created onboarding requests in the past\
    **WHEN** I click on the Access Onboarding Portal in the Onboarding home page (onboarding/application/info)\
    **AND** I login using my account\
    **THEN** I am redirected to the onboarding request list page (*/onboarding/application/onboarding-requests)*\
    **AND** I see a button to create a new onboarding request\
    **AND** I see the paginated list of my onboarding requests \
    **AND** for each onboarding request, I see the columns Request Status, Organisation Name, Participant Type, Request Date, Last change date, Actions\
    **AND** I can filter the list by Request Status and Organisation name\
    **AND** I can sort by Organisation Name, Request Date and Last change date
3. **GIVEN** that I am logged in as an Applicant\
    **AND** I \*\* navigate to the list of my onboarding requests\
    **WHEN** I click on the eye icon in the Actions column\
    **THEN** I am redirected to the onboarding request details page (/onboarding/application/onboarding-requests/{onboardingRequestId})
4. **GIVEN** that I am logged in as an Applicant\
    **WHEN** I open the legacy page (/onboarding/application/additional-request) \
    **THEN** I am redirected to the onboarding request list page (/onboarding/application/onboarding-requests)
5. **GIVEN** that I am logged in as applicant\
    **WHEN** I navigate to the onboarding request details page (/onboarding/application/onboarding-requests/{onboardingRequestId})\
    **AND** the onboarding request does not belong to me or does not exist\
    **THEN** I see a page stating that the user does not have the permissions to see the page
6. **GIVEN** that I am logged in as applicant\
    **WHEN** I create a new onboarding request\
    **THEN** I am redirected to the newly created onboarding request detailed page

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24291 - Applicant creates multiple onboarding requests](../README.md) (Epic)

