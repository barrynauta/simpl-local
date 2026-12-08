<!--
key: SIMPL-31017
type: Story
summary: "[UI] Applicant deletes their account"
status: DevTeam PBI is ready for Implementation check
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-31418]
created: 2026-07-31
updated: 2026-12-01
-->

# SIMPL-31017 - [UI] Applicant deletes their account

> **Trace:** [SA10 · SIMPL-31414](../../../../README.md) (L0) › [SIMPL-31416](../../../README.md) (L1) › [SIMPL-31417](../../README.md) (L2) › [SIMPL-31418](../README.md) (Epic) › SIMPL-31017 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

user of Dataspace Governance Authority with the Applicant role (APPLICANT)

**I want to**

via UI, view my profile details and delete my account

**so that**

I can review my personal data and remove it from the system when I no longer need my account.

**Acceptance Criteria:**

1. **GIVEN** that I am logged in with the APPLICANT role\
    **WHEN** I open the navbar dropdown menu in the top right corner\
    **THEN** I see a "My Profile" menu item
2. **GIVEN** that I am logged in with the APPLICANT role\
    **WHEN** I click the "My Profile" menu item\
    **THEN** I am taken to the My Profile page\
    **AND** I see my first name, last name, and email\
    **AND** I see a "Delete Profile" button
3. **GIVEN** that I am on the My Profile page\
    **WHEN** I click the "Delete Profile" button \
    **THEN** a confirmation modal appears with the message "Your account will be deleted from the system. Onboarding requests that have not yet been approved will also be deleted, while approved onboarding requests will remain in the system. You will be logged out now and will no longer be able to manage onboarding requests."
4. **GIVEN** that the confirmation modal is displayed\
    **WHEN** I confirm the deletion\
    **THEN** my account deletion is triggered (by invoking the DELETE /tier1/v2/user API)\
    **AND** I see a confirmation message stating "Your account has been disabled and will be deleted soon"\
    **AND** I am redirected to the onboarding home page /onboarding/application/info
5. **GIVEN** that the confirmation modal is displayed\
    **WHEN** I cancel or dismiss the modal\
    **THEN** my account is not deleted\
    **AND** I remain on the My Profile page

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-31418 - Applicant deletes personal information from onboarding applications](../README.md) (Epic)

