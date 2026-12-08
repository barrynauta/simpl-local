<!--
key: SIMPL-22684
type: Story
summary: "[UI] Applicant creates or resume onboarding process after Keycloak registration"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-19151]
created: 2025-12-31
updated: 2026-12-01
-->

# SIMPL-22684 - [UI] Applicant creates or resume onboarding process after Keycloak registration

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1291](../../../README.md) (L1) › [SIMPL-1673](../../README.md) (L2) › [SIMPL-19151](../README.md) (Epic) › SIMPL-22684 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This user story implements the improved registration flow as outlined in the New Applicant Onboarding Registration Flow proposal. While SIMPL-21608 established the initial redirection logic specifically for eIDAS users, this story extends that mechanism to include users who register manually via Keycloak. The goal is to provide a single, unified mechanism to handle onboarding request creation and resumption, regardless of whether the user authenticates via an external identity provider or standard registration.*

- *Attachment "Onboarding Flow - Current": Illustrates the status after SIMPL-21608.*
- *Attachment "Onboarding Flow - New": Illustrates the final flow after this user story is implemented.*

*Note that the email confirmation step (3b) is out of the scope of this user story, as it is only a configuration to be documented in the User Manual.*

---

**As A**

user responsible for onboarding an applicant dataspace participant logged in to the public dataspace onboarding site (APPLICANT), navigating to the public onboarding page (/onboarding/application/info)

**I want**

via UI, to be able to register my account using Keycloak

**So that**

I can create my onboarding request as authenticated user and my registration identity attributes can be used during the onboarding request creation

**Acceptance Criteria**

1. *\[DEPRECATES AC1, AC2 of SIMPL-21608. The "Access the onboarding portal" button will replace both the "Login with EIDAS". The eIDAS login button will appear in the Keycloak login/registration page\]*\
    **GIVEN** that I am a user wanting to create a new onboarding request on behalf of my organisation\
    **WHEN** I open the public onboarding page \
    **THEN** I see a "Access the onboarding portal" button ^(1)^
2. **GIVEN** that I am a user wanting to create a new onboarding request on behalf of my organisation\
    **WHEN** I click on the "Access the onboarding portal" button\
    **THEN** I am redirected to the Keycloak Login page\
    **AND** the page allows to log in with an existing account or register a new one\
    **AND** it contains the link to authenticate with an external identity provider (such as eIDAS), if configured
3. **GIVEN** that I am a user wanting to create a new onboarding request on behalf of my organisation\
    **AND** I want to register without using any external identity provider  \
    **WHEN** I click on Register\
    **THEN** I see the Keycloak registration form with the username, first name, last name, email and password form
4. **GIVEN** that I am a user wanting to create a new onboarding request on behalf of my organisation\
    **AND** I want to register without using any external identity provider  \
    **AND** the terms and conditions are enabled in the Keycloak administration panel\
    **AND** the *termsText* and *acceptTerms* labels have been customised\
    **WHEN** I click on Register\
    **THEN** the Keycloak registration form also shows the required terms and conditions\
    **AND** the terms and conditions acceptance is required to complete the registration
5. **GIVEN** that I am a user wanting to create a new onboarding request on behalf of my organisation\
    **WHEN** I complete the registration\
    **THEN** I am redirected to the new onboarding request creation page
6. **GIVEN** that I am a user wanting to create a new onboarding request on behalf of my organisation\
    **AND** I log out after registration\
    **WHEN** I log in with my newly created credentials\
    **THEN** I am redirected to the new onboarding request creation page
7. **GIVEN** that I am a user wanting to create a new onboarding request on behalf of my organisation\
    **WHEN** I open the page to create an onboarding request\
    **THEN** I see the form to insert the organisation name and the participant type
8. **GIVEN** that the onboarding creation form is completed with all the information\
    **WHEN** I click on the submit button\
    **THEN** the POST tier1/v2/onboardingRequests is invoked (SIMPL-22686)\
    **AND** the user is redirected to the newly created onboarding request
9. **GIVEN** that the onboarding creation form is not filled out\
    **WHEN** I open the onboarding creation page\
    **THEN** the submit button is disabled

*(1) The "Access the onboarding portal" will work as described only by enabling the eIDAS feature in the frontend configurations, and will be implemented as the default behaviour after the implementation of SIMPL-23304 and SIMPL-23293.*

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19151 - Onboarding organizations via eIDAS](../README.md) (Epic)

