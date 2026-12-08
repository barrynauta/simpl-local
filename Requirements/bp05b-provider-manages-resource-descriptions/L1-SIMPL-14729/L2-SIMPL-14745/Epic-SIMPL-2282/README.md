<!--
key: SIMPL-2282
type: Epic
summary: A Provider receives notifications about validation errors via UI or API
status: Defined
priority: Low
epic_name: A Provider receives notifications about validation errors via UI or API
requirement_type: [Functional]
parents: [SIMPL-14745]
children: [SIMPL-21642]
created: 2024-07-04
updated: 2026-12-01
-->

# SIMPL-2282 - A Provider receives notifications about validation errors via UI or API

> **Trace:** [BP05B · SIMPL-10768](../../../README.md) (L0) › [SIMPL-14729](../../README.md) (L1) › [SIMPL-14745](../README.md) (L2) › SIMPL-2282 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider receives notifications about validation errors via UI or API**

<!-- field: description -->
## Description

### Storycard

| | |
| --- | --- |
| As a | Provider |
| I want | to receive notifications about errors during validation on Governance Authority via UI or API |
| so that | I can to correct the Resource description and resubmit it for publication. |

### Acceptance criteria

| Scenario | A provider receives notifications about validation errors via UI or API |
| --- | --- |
| Given | I am authenticated as Provider |
| and | I have a role authorising the management of Resource descriptions |
| and | I have created a Resource description or a new version of a Resource description |
| and | there are errors in the Resource description or new version of a Resource description |
| when | I submit the new Resource description or new version of a Resource description |
| and | the Governance Authority validates the resource description or new version of a Resource description |
| then | the validation errors are provided via UI or API |

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-14745 - A Provider signs and submits a new Resource description or a new version of a Resource description](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-21642 - \[UI\] A Provider views notifications about validation errors](Story-SIMPL-21642/README.md) (Story)

