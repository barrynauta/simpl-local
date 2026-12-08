<!--
key: SIMPL-31518
type: Story
summary: Participant tracks participant profile updates
status: DevTeam PBI is ready for Implementation check
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-31432]
created: 2026-08-12
updated: 2026-12-01
-->

# SIMPL-31518 - Participant tracks participant profile updates

> **Trace:** [BP12B · SIMPL-10777](../../../../README.md) (L0) › [SIMPL-2953](../../../README.md) (L1) › [SIMPL-2949](../../README.md) (L2) › [SIMPL-31432](../README.md) (Epic) › SIMPL-31518 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

user of a participant with the Tier 2 setup administration role (ONBOARDER_M)

**I want to**

automatically store a business log when my profile is updated

**so that**

I can ensure accountability and traceability of profile changes for my participant

**Acceptance Criteria**

1. **GIVEN** I am a user with the ONBOARDER_M role\
    **WHEN** I update the contact email of my participant (SIMPL-31486)\
    **AND** the Governance Authority confirms the update (SIMPL-31485)\
    **THEN** a business log for the update is created\
    **AND** the business log contains my user ID, participant ID, the participant organisation, the old contact email and the updated contact email\
    **AND** the business operation is PARTICIPANT_PROFILE_UPDATED

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-31432 - Participant tracks participant profile updates](../README.md) (Epic)

