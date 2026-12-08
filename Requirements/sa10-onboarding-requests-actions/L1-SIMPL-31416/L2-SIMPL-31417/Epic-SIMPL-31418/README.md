<!--
key: SIMPL-31418
type: Epic
summary: Applicant deletes personal information from onboarding applications
status: In Progress
priority: Low
epic_name: Applicant deletes personal information from onboarding applications
requirement_type: [Functional]
parents: [SIMPL-31417]
children: [SIMPL-31017, SIMPL-31512, SIMPL-31693, SIMPL-33807, SIMPL-33808]
created: 2026-08-11
updated: 2026-12-03
-->

# SIMPL-31418 - Applicant deletes personal information from onboarding applications

> **Trace:** [SA10 · SIMPL-31414](../../../README.md) (L0) › [SIMPL-31416](../../README.md) (L1) › [SIMPL-31417](../README.md) (L2) › SIMPL-31418 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **Applicant deletes personal information from onboarding applications**

<!-- field: description -->
## Description

**As an**

Applicant

**I want to**

delete my personal account data (first name, surname, email) from the onboarding system

**so that**

I no longer have personal information retained in the onboarding application once I no longer need my account.

**Acceptance Criteria**

1. **GIVEN** I am an Applicant, with an account containing personal data \
    **WHEN** I request the deletion of my account data\
    **THEN** my first name, surname, and email are removed from the onboarding system
2. **GIVEN** I have onboarding requests that have already been approved\
    **WHEN** I delete my account data\
    **THEN** those approved onboarding requests remain in the system\
    **AND** no longer contain any reference to me
3. **GIVEN** I have onboarding requests that have not yet been approved or rejected\
    **WHEN** I delete my account data\
    **THEN** those onboarding requests are also deleted from the system

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-31417 - Applicant deletes personal information from onboarding applications](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-31017 - \[UI\] Applicant deletes their account](Story-SIMPL-31017/README.md) (Story)
- 🔗 [SIMPL-31512 - \[API\] Applicant deletes their account](Story-SIMPL-31512/README.md) (Story)
- 🔗 [SIMPL-31693 - Batch job finalises deletion of applicant accounts marked for removal](Story-SIMPL-31693/README.md) (Story)
- 🔗 [SIMPL-33807 - \[API\] Delete applicant email from participant profile](Story-SIMPL-33807/README.md) (Story)
- 🔗 [SIMPL-33808 - \[IMPROVEMENT\] Batch job deletes applicant email from participant profile](Story-SIMPL-33808/README.md) (Story)

