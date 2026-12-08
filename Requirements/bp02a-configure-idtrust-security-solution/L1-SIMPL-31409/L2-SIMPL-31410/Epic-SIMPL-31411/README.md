<!--
key: SIMPL-31411
type: Epic
summary: Governance Authority configures terms and conditions for Applicants
status: In Progress
priority: Low
epic_name: Governance Authority configures terms and conditions for Applicants
requirement_type: [Functional]
parents: [SIMPL-31410]
children: [SIMPL-34233]
created: 2026-08-11
updated: 2026-12-01
-->

# SIMPL-31411 - Governance Authority configures terms and conditions for Applicants

> **Trace:** [BP02A · SIMPL-18783](../../../README.md) (L0) › [SIMPL-31409](../../README.md) (L1) › [SIMPL-31410](../README.md) (L2) › SIMPL-31411 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **Governance Authority configures terms and conditions for Applicants**

<!-- field: description -->
## Description

**As a**

Governance Authority

**I want to**

define and update mandatory terms and conditions text that Applicants must accept during registration, with acceptance enforced and timestamped, and re-acceptance triggered whenever the content changes

**so that**

I can ensure Applicant consent to my organisation's terms is captured before any onboarding request is submitted.

**Acceptance Criteria:**

1. **GIVEN** the Governance Authority configures new terms and conditions for the first time\
    **WHEN** a new Applicant registers to the platform to create new onboarding requests\
    **THEN** the terms and conditions are presented to the Applicant\
    **AND** their acceptance is mandatory to complete the registration
2. **GIVEN** an Applicant accepts the current terms and conditions\
    **WHEN** the acceptance is submitted\
    **THEN** the timestamp of acceptance is recorded against the Applicant's account
3. **GIVEN** an Applicant has previously accepted a version of the terms and conditions\
    **WHEN** the Governance Authority updates the terms and conditions content\
    **THEN** the Applicant is prompted to accept the updated terms and conditions the next time they access their account

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-31410 - Governance Authority configures onboarding terms and conditions](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-34233 - Applicant accepts changed Terms and Conditions](Story-SIMPL-34233/README.md) (Story)

