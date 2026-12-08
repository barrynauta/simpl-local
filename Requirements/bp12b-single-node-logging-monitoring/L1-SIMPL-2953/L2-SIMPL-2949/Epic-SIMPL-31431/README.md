<!--
key: SIMPL-31431
type: Epic
summary: Governance Authority tracks participant profile updates
status: In Progress
priority: Low
epic_name: Governance Authority tracks participant profile updates
requirement_type: [Non-Functional]
parents: [SIMPL-2949]
children: [SIMPL-31517]
created: 2026-08-11
updated: 2026-12-03
-->

# SIMPL-31431 - Governance Authority tracks participant profile updates

> **Trace:** [BP12B · SIMPL-10777](../../../README.md) (L0) › [SIMPL-2953](../../README.md) (L1) › [SIMPL-2949](../README.md) (L2) › SIMPL-31431 (Epic)
>
> **Epic** · Requirement Type: **Non-Functional**
>
> Epic Name: **Governance Authority tracks participant profile updates**

<!-- field: description -->
## Description

**As a**

Governance Authority

**I want to**

automatically store a business log when a participant updates its profile

**so that**

I can ensure accountability and traceability of participant profile changes

**Acceptance Criteria**

1. **GIVEN** a participant is onboarded\
    **WHEN** the participant updates its contact email\
    **THEN** a business log for the update is created\
    **AND** the business log contains the participant ID, the participant organisation, the old contact email and the updated contact email

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2949 - A Participant logs business actions when they are performed](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-31517 - Governance Authority tracks participant profile updates](Story-SIMPL-31517/README.md) (Story)

