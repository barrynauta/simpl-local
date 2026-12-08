<!--
key: SIMPL-21608
type: Story
summary: "[UI] Applicant creates or resumes onboarding process after eIDAS login"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-19151]
created: 2025-12-01
updated: 2026-12-01
-->

# SIMPL-21608 - [UI] Applicant creates or resumes onboarding process after eIDAS login

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1291](../../../README.md) (L1) › [SIMPL-1673](../../README.md) (L2) › [SIMPL-19151](../README.md) (Epic) › SIMPL-21608 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This user story describes the initial step for an Applicant to initiate an onboarding request using its eIDAS credentials, as well as the redirection of a user to its own onboarding request.*

*For this user story, a new onboarding request creation page will be created. This new onboarding request creation page assumes that the applicant authenticates using eIDAS. The current onboarding request (and account creation page) remains in place for users who do not use eIDAS login.*

*If approved, the new \[REDACTED\]  will allow to remove the old onboarding request creation page and keep the new one also for users who registered through the Keycloak registration form.*

**\[image: image-2025-12-10-17-30-38-029.png\]**

---

**As A**

user responsible for onboarding an applicant dataspace participant logged in to the public dataspace onboarding site (APPLICANT), navigating to the public onboarding page (/onboarding/application/info)

**I want**

via UI, to be able to use my eIDAS credentials to initialise a new onboarding process or resume an existing one

**So that**

My eIDAS identity attributes can be used during the onboarding request creation and validation

**Acceptance Criteria**

1. **GIVEN** that I am a user wanting to create a new onboarding request on behalf of my organisation\
    **AND** eIDAS login is enabled in the deployment configurations of the onboarding frontend component (1)\
    **WHEN** I open the public onboarding page \
    **THEN** I see a "Login with eIDAS" button
2. **GIVEN** that I am a user wanting to create a new onboarding request on behalf of my organisation\
    **WHEN** I click on the "Login with eIDAS" button\
    **THEN** I am redirected to the eIDAS login page (SIMPL-20245)
3. **GIVEN** that I am a user wanting to create a new onboarding request on behalf of my organisation\
    **WHEN** I complete the eIDAS Login\
    **THEN** I am redirected to the new onboarding request creation page\
    **AND** the page contains a form that requires the input of first name, last name, email, organisation name and participant type
4. **GIVEN** that I am an applicant user wanting to resume an onboarding request created in the past using my eID account\
    **WHEN** I complete the eIDAS Login\
    **THEN** I am redirected to the onboarding request details page
5. **GIVEN** that I am an applicant user wanting to create a new onboarding request on behalf of my organisation\
    **AND** I am authenticated with an authentication method different from eIDAS\
    **WHEN** I navigate to the new onboarding request creation page \
    **THEN** I am redirected to my onboarding request
6. **GIVEN** that I am a user wanting to create a new onboarding request on behalf of my organisation\
    **WHEN** I open the page to create an onboarding request\
    **THEN** the GET v1/user/onboardingData is invoked (SIMPL-20636)\
    **AND** the onboarding creation form is populated with the data coming from the API\
    **AND** data from the API cannot be modified
7. **GIVEN** that the onboarding creation form is completed with all the information\
    **WHEN** I click on the submit button\
    **THEN** the POST tier1/v2/onboardingRequests is invoked (SIMPL-21602)\
    **AND** the user is redirected to the newly created onboarding request

*(1) By default, this feature is disabled on the component, and should be enabled at deployment time by the IT Administrators installing the component into the agent (see last AC).*

***NOTE FOR TESTERS: the integration with the onboarding frontend will be completed in sprint 29 and in the meantime must be considered a preview. Activating it may invalidate some operations on the onboarding administration pages. We recommend to disable it after testing this feature.***

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19151 - Onboarding organizations via eIDAS](../README.md) (Epic)

