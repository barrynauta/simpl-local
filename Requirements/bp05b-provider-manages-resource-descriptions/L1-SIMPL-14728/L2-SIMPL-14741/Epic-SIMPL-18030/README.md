<!--
key: SIMPL-18030
type: Epic
summary: A Provider updates the usage policies of a new version of a resource description by using policy template via UI
status: In Progress
priority: Low
epic_name: A Provider updates the usage policies of a new version of a resource description by using policy template via UI
requirement_type: [Functional]
parents: [SIMPL-14741]
children: [SIMPL-31575, SIMPL-31576, SIMPL-31577, SIMPL-31578, SIMPL-31579]
created: 2025-09-09
updated: 2026-12-03
-->

# SIMPL-18030 - A Provider updates the usage policies of a new version of a resource description by using policy template via UI

> **Trace:** [BP05B · SIMPL-10768](../../../README.md) (L0) › [SIMPL-14728](../../README.md) (L1) › [SIMPL-14741](../README.md) (L2) › SIMPL-18030 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider updates the usage policies of a new version of a resource description by using policy template via UI**

<!-- field: description -->
## Description

### Storycard

| | |
| --- | --- |
| As a | Provider end user |
| I want to | update the usage policies using an usage policy template to a new version of a resource description via UI |
| so that | I can ensure that the use of the the new resource description and the underlying resource is aligned with my internal rules and obligations.  |

### Acceptance criteria

**Acceptance Criterion 1: Add usage policies to a new version of a resource description**

| | |
| --- | --- |
| **Scenario** | **A Provider assigns the usage policies of a new version of a resource description by using usage policy template via UI** |
| Given | I am authenticated as a Provider   |
| and  | I have a role authorising the management of resource descriptions |
| and | I am creating a new version of a resource description |
| When | I reach the step "Usage policies" in the wizard |
| Then | I can assign usage policies by using a usage policy template to the new resource description. |

**Acceptance Criterion 2: Remove usage policies from a new version of a resource description**

| | |
| --- | --- |
| **Scenario** | **A Provider removes the usage policies from a new version of a resource description which were assigned with usage policy template via UI** |
| Given | I am authenticated as a Provider   |
| and  | I have a role authorising the management of resource descriptions |
| and | I am creating a new version of a resource description |
| When | I reach the step "Usage policies" in the wizard |
| Then | I can remove usage policies which were assigned with a policy template from the new resource description. |

**Acceptance Criterion 3: Finish updates of a new version of the resource description**

| | |
| --- | --- |
| **Scenario** | **A Provider finishes updating usage policies of a new version of a resource description via UI** |
| Given | I am authenticated as a Provider   |
| and  | I have a role authorising the management of resource descriptions |
| and | I am creating a new resource description |
| When | I reach the step "Usage policies" in the wizard |
| and | I have assigned or removed usage policies from the new resource description |
| Then | I can navigate to the next step in the wizard. |

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-14741 - A Provider updates the usage policies of a new version of a Resource description](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-31575 - \[UI\] Provider sees the usage policies carried over from the previous resource description version](Story-SIMPL-31575/README.md) (Story)
- 🔗 [SIMPL-31576 - \[UI\] Provider selects a usage policy template in the new resource description version wizard](Story-SIMPL-31576/README.md) (Story)
- 🔗 [SIMPL-31577 - \[UI\] Provider fills in the usage policy template parameters in the new resource description version wizard](Story-SIMPL-31577/README.md) (Story)
- 🔗 [SIMPL-31578 - \[UI\] Provider removes a usage policy from the new resource description version](Story-SIMPL-31578/README.md) (Story)
- 🔗 [SIMPL-31579 - \[UI\] Provider saves the updated usage policies on the new resource description version](Story-SIMPL-31579/README.md) (Story)

