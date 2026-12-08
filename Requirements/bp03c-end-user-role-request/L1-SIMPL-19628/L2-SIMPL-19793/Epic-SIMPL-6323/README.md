<!--
key: SIMPL-6323
type: Epic
summary: "Dataspace Participant - Handling end user's role requests"
status: Defined
priority: Low
epic_name: "Dataspace Participant - Handling end user's role requests"
requirement_type: [Functional]
parents: [SIMPL-19793]
children: [SIMPL-20558, SIMPL-20559, SIMPL-20560, SIMPL-21472, SIMPL-21473, SIMPL-21480, SIMPL-21683]
created: 2024-10-17
updated: 2026-12-01
-->

# SIMPL-6323 - Dataspace Participant - Handling end user's role requests

> **Trace:** [BP03C · SIMPL-19611](../../../README.md) (L0) › [SIMPL-19628](../../README.md) (L1) › [SIMPL-19793](../README.md) (L2) › SIMPL-6323 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **Dataspace Participant - Handling end user's role requests**

<!-- field: description -->
## Description

**As a**

dataspace participant

**I want to**

approve or reject end-users' requests for roles and, in case of approval assign one or more roles

**so that**

I can ensure that users are granted appropriate access rights

**Acceptance Criteria**

1. **GIVEN** I am a Dataspace Participant user with the appropriate role\
    **WHEN** I approve a role request submitted by an end user\
    **AND** I select a role to be assigned to the end user\
    **THEN** the selected role is assigned to the end user
2. **GIVEN** I am a Dataspace Participant user with the appropriate role\
    **WHEN** I reject a role request submitted by an end user\
    **THEN** the end user's roles list remains unchanged

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19793 - End User Role Request Review](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-20558 - \[API\] Participant retrieves the list of end users role requests](Story-SIMPL-20558/README.md) (Story)
- 🔗 [SIMPL-20559 - \[API\] Participant retrieves a role request of an end user](Story-SIMPL-20559/README.md) (Story)
- 🔗 [SIMPL-20560 - \[API\] Participant processes a role request of an end user during review](Story-SIMPL-20560/README.md) (Story)
- 🔗 [SIMPL-21472 - \[UI\] Participant Tier 1 User Roles manager views role requests](Story-SIMPL-21472/README.md) (Story)
- 🔗 [SIMPL-21473 - \[UI\] Participant Tier 1 User Roles manager reviews role requests](Story-SIMPL-21473/README.md) (Story)
- 🔗 [SIMPL-21480 - \[UI\] Participant Tier 1 User Roles manager views the detail of a role requests](Story-SIMPL-21480/README.md) (Story)
- 🔗 [SIMPL-21683 - \[UI\] \[IMPROVEMENT\] SIMPL_USER role pre-selected in the role request review page in the Participant's Agent](Story-SIMPL-21683/README.md) (Story)

