<!--
key: SIMPL-31693
type: Story
summary: Batch job finalises deletion of applicant accounts marked for removal
status: DevTeam PBI is ready for Implementation check
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-31418]
created: 2026-08-14
updated: 2026-12-01
-->

# SIMPL-31693 - Batch job finalises deletion of applicant accounts marked for removal

> **Trace:** [SA10 · SIMPL-31414](../../../../README.md) (L0) › [SIMPL-31416](../../../README.md) (L1) › [SIMPL-31417](../../README.md) (L2) › [SIMPL-31418](../README.md) (Epic) › SIMPL-31693 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

Governance Authority account deletion batch job

**I want to**

periodically process applicant accounts marked for deletion, removing them from Keycloak and anonymising their data in the database

**so that**

applicant accounts that have been marked for deletion are fully and permanently processed, without requiring further action from the Applicant.

**Acceptance Criteria:**

1. **GIVEN** the batch job runs\
    **WHEN** it queries the applicant table\
    **THEN** it retrieves all applicant accounts marked as deleted = true
2. **GIVEN** an applicant account marked for deletion is found\
    **AND** a corresponding user exists in Keycloak\
    **WHEN** the batch job processes that account\
    **THEN** the user is deleted from Keycloak
3. **GIVEN** an applicant account marked for deletion is found\
    **AND** no corresponding user exists in Keycloak (lookup by email)\
    **WHEN** the batch job processes that account\
    **THEN** the batch job assumes the Keycloak user was already deleted in a previous run\
    **AND** proceeds with the database cleanup for that account
4. **GIVEN** the Keycloak deletion step (or lookup) for an account has completed, whether the user was deleted or was already absent\
    **WHEN** the batch job processes that account\
    **THEN** the applicant row is deleted from the database
5. **GIVEN** an applicant account marked for deletion has comments on one or more onboarding requests\
    **WHEN** the batch job processes that account\
    **THEN** the applicant's name is removed from those comments\
    **AND** the content of the comments themselves is retained
6. **GIVEN** an applicant account marked for deletion has onboarding requests that are not yet approved or rejected (currently 'IN PROGRESS', 'IN REVIEW', or 'EVALUATING' status)\
    **WHEN** the batch job processes that account\
    **THEN** those onboarding requests and their associated documents are deleted from the system
7. **GIVEN** an applicant account marked for deletion has onboarding requests that are approved or rejected (currently 'APPROVED', 'REJECTED')\
    **WHEN** the batch job processes that account\
    **THEN** those onboarding requests are NOT deleted from the system
8. **GIVEN** an applicant account marked for deletion is being processed by the batch job\
    **WHEN** the deletion of the account data is completed (keycloak + db)\
    **THEN** an email is sent to the applicant\
    **AND** the subject is "Account deleted"\
    **AND** the body of the message is "Your account has been deleted from the onboarding application of dataspace ${dataspaceName}"
9. **GIVEN** Keycloak is not available when the batch job runs\
    **WHEN** the batch job attempts to process an applicant account marked for deletion\
    **THEN** no action is taken on that account\
    **AND** the account remains marked for deletion, to be retried on the next run

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-31418 - Applicant deletes personal information from onboarding applications](../README.md) (Epic)

