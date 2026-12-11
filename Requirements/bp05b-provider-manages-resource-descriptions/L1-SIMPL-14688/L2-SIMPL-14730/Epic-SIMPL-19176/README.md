<!--
key: SIMPL-19176
type: Epic
summary: A Provider retrieves from the Governance Authority the schema of a published resource type
status: Defined
priority: Medium
epic_name: A Provider retrieves from the Governance Authority the schema of a published resource type
requirement_type: [Functional]
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-14730]
children: [SIMPL-20514, SIMPL-20613, SIMPL-23442, SIMPL-24335]
created: 2025-10-07
updated: 2026-12-01
-->

# SIMPL-19176 - A Provider retrieves from the Governance Authority the schema of a published resource type

> **Trace:** [BP05B · SIMPL-10768](../../../README.md) (L0) › [SIMPL-14688](../../README.md) (L1) › [SIMPL-14730](../README.md) (L2) › SIMPL-19176 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider retrieves from the Governance Authority the schema of a published resource type**

<!-- field: description -->
## Description

### Storycard

| | |
| --- | --- |
| As a | Provider |
| I want | to retrieve the schema of a published resource type from the Governance Authority |
| so that | I can start the creation of a new resource description. |

### Acceptance criteria

| Scenario | A Provider retrieves the schema of a published resource type |
| --- | --- |
| Given | I am authenticated as a Provider |
| and | I have a role authorising the management of Resource Descriptions |
| When | I request the schema of a published resource type from the Governance Authority |
| then | I receive the schema of the published resource type. |

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-14730 - A provider retrieves a Resource type](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-20514 - API for Schema Managament Webhook Notification and Trigger Schema Update](Story-SIMPL-20514/README.md) (Story)
- 🔗 [SIMPL-20613 - \[UI\] A provider selects the Resource type in the UI](Story-SIMPL-20613/README.md) (Story)
- 🔗 [SIMPL-23442 - \[API\] API for retrieving a specific schema version (schema-sync-adapter)](Story-SIMPL-23442/README.md) (Story)
- 🔗 [SIMPL-24335 - \[API\] API for retrieving a specific schema version (sd-tooling-be)](Story-SIMPL-24335/README.md) (Story)

