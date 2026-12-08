<!--
key: SIMPL-2408
type: Epic
summary: Dataspace Participant - Retrieve end user assigned roles and identity attributes
status: Defined
priority: Low
epic_name: Dataspace Participant - Retrieve end user assigned roles and identity attributes
requirement_type: [Functional]
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-1689]
children: [SIMPL-19920]
created: 2024-07-04
updated: 2026-12-01
-->

# SIMPL-2408 - Dataspace Participant - Retrieve end user assigned roles and identity attributes

> **Trace:** [BP03B · SIMPL-10766](../../../README.md) (L0) › [SIMPL-1290](../../README.md) (L1) › [SIMPL-1689](../README.md) (L2) › SIMPL-2408 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **Dataspace Participant - Retrieve end user assigned roles and identity attributes**

<!-- field: description -->
## Description

**As a**

Dataspace participant user with the appropriate role,

**I want to**

get the end user assigned roles and identity attributes,

**So that**

I can get an overview of end user permissions within Participant agent and Dataspace based on their roles and attributes.

**Acceptance Criteria**

1. **GIVEN** that I am a Dataspace Participant user with the appropriate role\
    **WHEN** I retrieve the end user's configuration\
    **THEN** I get an overview of the roles assigned and the related identity attributes

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-1689 - Users and roles configuration](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-19920 - \[API\] \[IMPROVEMENT\] Participant retrieves the list of roles assigned to the specified user](Story-SIMPL-19920/README.md) (Story)

