<!--
key: SIMPL-23304
type: Story
summary: "[UI] Deprecate the legacy onboarding request creation page"
status: DevTeam PBI is ready for Implementation check
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-19151]
created: 2026-01-21
updated: 2026-12-01
-->

# SIMPL-23304 - [UI] Deprecate the legacy onboarding request creation page

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1291](../../../README.md) (L1) › [SIMPL-1673](../../README.md) (L2) › [SIMPL-19151](../README.md) (Epic) › SIMPL-23304 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This story deprecates the current default button "Register for this dataspace" in the onboarding welcome page (SIMPL-256) and the related legacy onboarding request creation form (SIMPL-257).*

*In SIMPL-22684 a "Access the onboarding portal" button has been implemented and triggers the new applicant registration flow. However, the button is hidden behind the eIDAS feature flag as it requires the realm Keycloak realm split to work properly. With this story, the "Access the onboarding portal" button will become the only entry point for applicants that want to either resume their onboarding requests or register to create a new one.*

---

**As A**

user responsible for onboarding an applicant dataspace participant logged in to the public dataspace onboarding site (APPLICANT), navigating to the public onboarding page (/onboarding/application/info)

**I want**

via UI, to access a centralised landing page that allows me to manage my onboarding request lifecycle

**So that**

I have a unique entrypoint to either resume my onboarding request or register to create a new one.

**Acceptance Criteria**

1. **GIVEN** that I am an applicant user wanting to create a new onboarding request or resume my existing ones\
    **WHEN** I open the public onboarding page \
    **THEN** I see an "Access the onboarding portal" button regardless eIDAS is enabled or not
2. **GIVEN** that I am not logged in\
    **WHEN** I navigate to the legacy /onboarding/application/request (see attached screenshot)\
    **THEN** I am redirected to the Keycloak login page
3. **GIVEN** that I am logged in as applicant\
    **AND** I have already created an onboarding request in the past\
    **WHEN** I navigate to the legacy /onboarding/application/request\
    **THEN** I am redirected to the details of my onboarding request
4. **GIVEN** that I am logged in as an applicant\
    **AND** I have not created an onboarding request in the past\
    **WHEN** I navigate to the legacy /onboarding/application/request\
    **THEN** I am redirected to the new onboarding request creation page (SIMPL-21608)

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19151 - Onboarding organizations via eIDAS](../README.md) (Epic)

