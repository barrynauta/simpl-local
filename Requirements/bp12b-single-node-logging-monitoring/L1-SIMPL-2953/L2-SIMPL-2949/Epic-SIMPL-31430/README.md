<!--
key: SIMPL-31430
type: Epic
summary: Governance Authority tracks business actions on onboarding data deletions
status: In Progress
priority: Low
epic_name: Governance Authority tracks business actions on onboarding data deletions
requirement_type: [Non-Functional]
parents: [SIMPL-2949]
children: [SIMPL-31516]
created: 2026-08-11
updated: 2026-12-03
-->

# SIMPL-31430 - Governance Authority tracks business actions on onboarding data deletions

> **Trace:** [BP12B · SIMPL-10777](../../../README.md) (L0) › [SIMPL-2953](../../README.md) (L1) › [SIMPL-2949](../README.md) (L2) › SIMPL-31430 (Epic)
>
> **Epic** · Requirement Type: **Non-Functional**
>
> Epic Name: **Governance Authority tracks business actions on onboarding data deletions**

<!-- field: description -->
## Description

**As a**

Governance Authority

**I want to**

automatically store a business log of all deletion operations performed on onboarding requests and applicant accounts

**so that**

I can ensure accountability and traceability of onboarding data deletion operations.

**Acceptance Criteria**

1. **GIVEN** I am a Governance Authority user who has deleted an onboarding request\
    **WHEN** the deletion is confirmed\
    **THEN** a business log of the deletion is created\
    **AND** the business log contains the identifier of the onboarding request, the organisation name, the participant type, the creation date, and (if approved) the identifier of the linked participant
2. **GIVEN** I am an Applicant who has deleted my account\
    **WHEN** the account deletion is confirmed\
    **THEN** a business log of the account deletion is created\
    **AND** the business log contains the id of the deleted account
3. **GIVEN** I am an Applicant who has deleted my account\
    **WHEN** the account deletion is confirmed\
    **THEN** a business log for each deleted onboarding request is deleted \
    **AND** the business log contains the identifier of the onboarding request, the organisation name, the participant type and the creation date
4. **GIVEN** I am a user responsible for onboarding a dataspace participant who has deleted an onboarding request\
    **WHEN** the deletion is confirmed\
    **THEN** a business log of the deletion is created\
    **AND** the business log contains the identifier of the onboarding request, the organisation name, the participant type and the creation date

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2949 - A Participant logs business actions when they are performed](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-31516 - Governance Authority tracks business actions on onboarding data deletions](Story-SIMPL-31516/README.md) (Story)

