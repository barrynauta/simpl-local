<!--
key: SIMPL-18028
type: Epic
summary: A Provider updates common metadata of a new version of a  Resource description via UI
status: Defined
priority: Medium
epic_name: A Provider updates common metadata of a new version of a  Resource description via UI
requirement_type: [Functional]
parents: [SIMPL-14738]
children: [SIMPL-18683, SIMPL-25147, SIMPL-25148, SIMPL-25170, SIMPL-25713]
created: 2025-09-09
updated: 2026-12-01
-->

# SIMPL-18028 - A Provider updates common metadata of a new version of a  Resource description via UI

> **Trace:** [BP05B · SIMPL-10768](../../../README.md) (L0) › [SIMPL-14728](../../README.md) (L1) › [SIMPL-14738](../README.md) (L2) › SIMPL-18028 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider updates common metadata of a new version of a  Resource description via UI**

<!-- field: description -->
## Description

### Storycard

| | |
| --- | --- |
| As a | Provider end user |
| I want | to update the common metadata of a new version of a resource description via UI |
| so that | I can align the resource description with the latest information related to my resource. |

### Acceptance criteria

| Scenario | A Provider updates common metadata of a new version of a resource description via UI |
| --- | --- |
| Given | I am authenticated as a Provider end user  |
| and  | I have a role authorising the management of resource descriptions |
| and | I am creating a new version of a resource description |
| when | I reach the step "Common metadata" in the wizard |
| then | the common metadata are prefilled with the values from the previous version |
| and | I can update common metadata. |

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-14738 - A Provider updates the common metadata of a new version of a Resource description](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-18683 - \[UI\] Provider updates common metadata to a new version of Resource description](Story-SIMPL-18683/README.md) (Story)
- 🔗 [SIMPL-25147 - \[API\] API for retrieving a resourceAddress info (EdcConnectorAdapter)](Story-SIMPL-25147/README.md) (Story)
- 🔗 [SIMPL-25148 - \[API\] API for retrieving a resourceAddress info (sd-tooling-be)](Story-SIMPL-25148/README.md) (Story)
- 🔗 [SIMPL-25170 - \[UI\] Retrieve resourceAddress info for updating/visualizing resource description](Story-SIMPL-25170/README.md) (Story)
- 🔗 [SIMPL-25713 - \[API\] Implement API to atomically enrich and sign a resourceDescription (SD-Tooling))](Story-SIMPL-25713/README.md) (Story)

