<!--
key: SIMPL-31432
type: Epic
summary: Participant tracks participant profile updates
status: In Progress
priority: Low
epic_name: Participant tracks participant profile updates
requirement_type: [Non-Functional]
parents: [SIMPL-2949]
children: [SIMPL-31518]
created: 2026-08-11
updated: 2026-12-03
-->

# SIMPL-31432 - Participant tracks participant profile updates

> **Trace:** [BP12B · SIMPL-10777](../../../README.md) (L0) › [SIMPL-2953](../../README.md) (L1) › [SIMPL-2949](../README.md) (L2) › SIMPL-31432 (Epic)
>
> **Epic** · Requirement Type: **Non-Functional**
>
> Epic Name: **Participant tracks participant profile updates**

<!-- field: description -->
## Description

**As a**

Participant

**I want to**

automatically store a business log when my profile is updated

**so that**

I can ensure accountability and traceability of my profile changes

**Acceptance Criteria**

1. **GIVEN** I am a user with the appropriate role\
    **WHEN** I update the contact email of my participant\
    **AND** the Governance Authority confirms the update\
    **THEN** a business log for the update is created\
    **AND** the business log contains my user ID, participant ID, the participant organisation, the old contact email and the updated contact email

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2949 - A Participant logs business actions when they are performed](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-31518 - Participant tracks participant profile updates](Story-SIMPL-31518/README.md) (Story)

