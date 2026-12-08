<!--
key: SIMPL-31512
type: Story
summary: "[API] Applicant deletes their account"
status: DevTeam PBI is ready for Implementation check
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-31418]
created: 2026-08-12
updated: 2026-12-01
-->

# SIMPL-31512 - [API] Applicant deletes their account

> **Trace:** [SA10 · SIMPL-31414](../../../../README.md) (L0) › [SIMPL-31416](../../../README.md) (L1) › [SIMPL-31417](../../README.md) (L2) › [SIMPL-31418](../README.md) (Epic) › SIMPL-31512 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

user of Dataspace Governance Authority with the Applicant role (APPLICANT)

**I want to**

via API, delete my account data (first name, surname, email)

**so that**

I no longer have personal information retained in the system once I no longer need my account.

**Acceptance Criteria:**

1. **GIVEN** I am an authenticated user with the APPLICANT role\
    **WHEN** I invoke DELETE /tier1/v2/user\
    **THEN** I receive a 204 No Content response\
    **AND** my account is disabled (on Keycloak)\
    **AND** my account data on the database is marked for deletion (deleted column to true)
2. **GIVEN** I am an authenticated user with the APPLICANT role\
    **AND** Keycloak is not available\
    **WHEN** I invoke DELETE /tier1/v2/user\
    **THEN** I receive a 504 Gateway timeout response \
    **AND** the response contains a message "The account cannot be deleted. Try again later."
3. **GIVEN** I am an authenticated user with the APPLICANT role\
    **AND** my account has already been marked for deletion\
    **WHEN** I invoke DELETE /tier1/v2/user \
    **THEN** I receive a 204 No Content response
4. **GIVEN** I am not authenticated\
    **WHEN** I invoke DELETE /tier1/v2/user\
    **THEN** I receive a 401 Unauthorized response

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-31418 - Applicant deletes personal information from onboarding applications](../README.md) (Epic)

