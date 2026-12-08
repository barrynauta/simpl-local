<!--
key: SIMPL-33808
type: Story
summary: "[IMPROVEMENT] Batch job deletes applicant email from participant profile"
status: DevTeam PBI is ready for Implementation check
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-31418]
created: 2026-09-23
updated: 2026-12-01
-->

# SIMPL-33808 - [IMPROVEMENT] Batch job deletes applicant email from participant profile

> **Trace:** [SA10 · SIMPL-31414](../../../../README.md) (L0) › [SIMPL-31416](../../../README.md) (L1) › [SIMPL-31417](../../README.md) (L2) › [SIMPL-31418](../README.md) (Epic) › SIMPL-33808 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This task improves SIMPL-31693 by adding an additional deletion step to the account deletion flow.*

*The deletion of a user account then will include:*

1. *the deletion of the account from Keycloak (SIMPL-31693)*
2. *the deletion of the user email from the participant profile (this improvement)*
3. *the deletion of the applicant account from the database (SIMPL-31693)*

---

**As a**

Governance Authority account deletion batch job

**I want to**

remove the applicant email from the participant associated with an approved onboarding reques

**so that**

applicant personal data is removed from dependent components when the applicant account is deleted

**Acceptance Criteria**

1. **GIVEN** an applicant account marked for deletion has onboarding requests that are approved\
    **AND** the onboarding request has a reference to the participant created after the approval\
    **WHEN** the batch job processes that account\
    **THEN** the batch job reads the participant ID from the onboarding request\
    **AND** it invokes the identity provider component API DELETE /tier1/v2/participants/{participantId}/applicant`/email`\
    **AND** the applicant email is deleted from the participant profile
2. **GIVEN** the DELETE /tier1/v2/participants/{participantId}/applicant has been invoked\
    **WHEN** an error is returned\
    **THEN** the batch job stops and does not proceed to delete the applicant data from the database

**Technical notes:**

- This API must be invoked after the deletion of the applicant account from Keycloak, but before the deletion of the applicant data from the onboarding database.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-31418 - Applicant deletes personal information from onboarding applications](../README.md) (Epic)

