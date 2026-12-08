<!--
key: SIMPL-23302
type: Story
summary: "[UI] Remove applicant user information input fields in the onboarding creation form"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-19151]
created: 2026-01-21
updated: 2026-12-01
-->

# SIMPL-23302 - [UI] Remove applicant user information input fields in the onboarding creation form

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1291](../../../README.md) (L1) › [SIMPL-1673](../../README.md) (L2) › [SIMPL-19151](../README.md) (Epic) › SIMPL-23302 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*SIMPL-23310 describes how basic user informations are managed by Keycloak also during eIDAS registration. SIMPL-22684 describes how these information are requested to the user during the standard Keycloak registration.*

*Given that first name, last name, and email address will always be handled by the keycloak registration form, the onboarding request creation page no longer needs to prompt or handle this information.*

---

**As an**

user responsible for onboarding an applicant dataspace participant logged in to the public dataspace onboarding site (APPLICANT), navigating to the public onboarding page (/onboarding/application/info)

**I want**

The onboarding request creation form to automatically inherit my identity details (First Name, Last Name, Email) from my active session without prompting me to enter them manually

**So that**

I only need to input the minimum amount of information required to create my onboarding request.

**Acceptance criteria**

1. **GIVEN** that I am a user wanting to create a new onboarding request on behalf of my organisation\
    **AND** I have never created an onboarding request before\
    **WHEN** I click on the "Access Onboarding Portal" button\
    **AND** I am redirected to the Keycloak Login page\
    **AND** either I register with Keycloak registration form or via an external identity provider (such as eIDAS)\
    **WHEN** the registration is completed\
    **THEN** I see the onboarding request creation form\
    **AND** I see the form to fill only participant type and organization name\
    **AND** the first name, the last name and the email are not prompted
2. **GIVEN** that I inserted participant type and organization name\
    **WHEN** I submit the creation request\
    **THEN** the applicant information is automatically linked to my onboarding request

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19151 - Onboarding organizations via eIDAS](../README.md) (Epic)

