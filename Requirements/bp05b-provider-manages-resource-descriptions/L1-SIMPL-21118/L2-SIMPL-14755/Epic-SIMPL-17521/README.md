<!--
key: SIMPL-17521
type: Epic
summary: A Provider notifies Consumers about a new version of a Resource description
status: In Progress
priority: Medium
epic_name: A Provider notifies Consumers about a new version of a Resource description
requirement_type: [Functional]
business_process: [5_A_provider_adds_a_new_Resource_to_Dataspace]
parents: [SIMPL-14755]
children: [SIMPL-21600]
created: 2025-08-28
updated: 2026-12-03
-->

# SIMPL-17521 - A Provider notifies Consumers about a new version of a Resource description

> **Trace:** [BP05B · SIMPL-10768](../../../README.md) (L0) › [SIMPL-21118](../../README.md) (L1) › [SIMPL-14755](../README.md) (L2) › SIMPL-17521 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **5_A_provider_adds_a_new_Resource_to_Dataspace**
>
> Epic Name: **A Provider notifies Consumers about a new version of a Resource description**

<!-- field: description -->
## Description

### Storycard

| | |
| --- | --- |
| As a |  Provider |
| I want | to notify the Consumers of a resource about a published new version of a Resource description |
| so that | so that Consumers can decide if any actions are required based on this new version. |

### Acceptance criteria

| Scenario | A Provider notifies Consumers about a new version of a Resource description |
| --- | --- |
| Given | I, the the Provider, have requested the publication of a new version of a resource description |
| When | the new version of the Resource description is published |
| Then | a notification about the new version is sent to the Consumers of the previous versions of the Resource description with an active contract. |

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-14755 - A Provider notifies Consumers about a new version of a Resource description](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-21600 - \[BE\] A Provider notifies Consumers about a new version of a Resource description](Story-SIMPL-21600/README.md) (Story)

