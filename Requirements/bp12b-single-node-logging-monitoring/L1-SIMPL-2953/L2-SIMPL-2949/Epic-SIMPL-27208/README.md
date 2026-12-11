<!--
key: SIMPL-27208
type: Epic
summary: Data provider logs business actions performed on consent assertions
status: Defined
priority: Low
epic_name: Data provider logs business actions performed on consent assertions
requirement_type: [Functional]
parents: [SIMPL-2949]
children: [SIMPL-28597]
created: 2026-05-06
updated: 2026-12-01
-->

# SIMPL-27208 - Data provider logs business actions performed on consent assertions

> **Trace:** [BP12B · SIMPL-10777](../../../README.md) (L0) › [SIMPL-2953](../../README.md) (L1) › [SIMPL-2949](../README.md) (L2) › SIMPL-27208 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **Data provider logs business actions performed on consent assertions**

<!-- field: description -->
## Description

**As a**

Data Provider

**I want to**

automatically store a business log of all creation, withdrawal, and reactivation operations performed on any consent assertion, including the reason behind each status change

**So that**

I can ensure accountability and traceability of the consent assertion lifecycle management.

**Acceptance Criteria:**

1. **GIVEN** I am a Data Provider user who has created a consent assertion\
    **WHEN** the creation is confirmed\
    **THEN** a business log of the creation is created\
    **AND** the business log contains the identifier, the name and type of the assertion
2. **GIVEN** I am a Data Provider user who has withdrawn a consent assertion\
    **WHEN** the withdrawal is confirmed\
    **THEN** a business log of the withdrawal is created\
    **AND** the business log contains the identifier and type of the assertion\
    **AND** the reason provided for the withdrawal
3. **GIVEN** I am a Data Provider user who has reactivated a consent assertion\
    **WHEN** the reactivation is confirmed\
    **THEN** a business log of the reactivation is created\
    **AND** the business log contains the identifier and type of the assertion\
    **AND** the reason provided for the reactivation

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2949 - A Participant logs business actions when they are performed](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-28597 - Data Provider logs business actions performed on consent assertions](Story-SIMPL-28597/README.md) (Story)

