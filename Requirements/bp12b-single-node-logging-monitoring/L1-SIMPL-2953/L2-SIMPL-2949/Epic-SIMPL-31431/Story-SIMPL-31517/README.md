<!--
key: SIMPL-31517
type: Story
summary: Governance Authority tracks participant profile updates
status: DevTeam PBI is ready for Implementation check
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-31431]
created: 2026-08-12
updated: 2026-12-01
-->

# SIMPL-31517 - Governance Authority tracks participant profile updates

> **Trace:** [BP12B · SIMPL-10777](../../../../README.md) (L0) › [SIMPL-2953](../../../README.md) (L1) › [SIMPL-2949](../../README.md) (L2) › [SIMPL-31431](../README.md) (Epic) › SIMPL-31517 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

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
    **WHEN** the participant updates its contact email (SIMPL-31485)\
    **THEN** a business log for the update is created\
    **AND** the business log contains the participant ID, the participant organisation, the old contact email and the updated contact email\
    **AND** the business operation is PARTICIPANT_PROFILE_UPDATED (1)

(1) Note: after the upgrade of the new logging library in SIMPL-33480, all business operations are in lower case format.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-31431 - Governance Authority tracks participant profile updates](../README.md) (Epic)

