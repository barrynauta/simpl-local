<!--
key: SIMPL-4887
type: Epic
summary: A Provider updates the access policies of a new version of a Resource description by using policy templatesvia UI
status: In Progress
priority: Low
epic_name: A Provider updates the access policies of a new version of a Resource description by using policy templatesvia UI
requirement_type: [Functional]
parents: [SIMPL-14740]
children: [SIMPL-31543, SIMPL-31544, SIMPL-31545, SIMPL-31546, SIMPL-31547]
created: 2024-09-18
updated: 2026-12-03
-->

# SIMPL-4887 - A Provider updates the access policies of a new version of a Resource description by using policy templatesvia UI

> **Trace:** [BP05B · SIMPL-10768](../../../README.md) (L0) › [SIMPL-14728](../../README.md) (L1) › [SIMPL-14740](../README.md) (L2) › SIMPL-4887 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider updates the access policies of a new version of a Resource description by using policy templatesvia UI**

<!-- field: description -->
## Description

### Storycard

| | |
| --- | --- |
| As a | Provider end user |
| I want to | to use, via UI, an access policy template to assign an access policy  to a new version of a resource description  |
| so that | I can ensure that the access to the new resource description and the underlying resource is aligned with my internal rules and obligations.  |

### Acceptance criteria

**Acceptance Criterion 1: Add access policies to a new version of a resource description**

| | |
| --- | --- |
| **Scenario** | **Provider assigns access policies of a new version of a resource description by using a policy template** |
| Given | I am authenticated as a Provider |
| and  | I have a role authorising the management of resource descriptions |
| and | I am creating a new version of a resource description |
| When | I reach the step "Access policies" in the wizard |
| Then  | I can retrieve the access policy templates |
| And | I can select the access policy template I want to use |
| And | I can fill in the parameters of the access policy template |

**Acceptance Criterion 2: Remove access policies from a new version of a resource description**

| | |
| --- | --- |
| **Scenario** | **A Provider removes access policy from a new version of a resource description which were assigned with a policy template via UI** |
| Given | I am authenticated as a Provider |
| and  | I have a role authorising the management of resource descriptions |
| and | I am creating a new version of a resource description |
| When | I reach the step "Access policies" in the wizard |
| Then | I can remove access policies which were assigned with a policy template from the new resource description. |

**Acceptance Criterion 3: Finish updates of a new version of the resource description**

| | |
| --- | --- |
| **Scenario** | **A Provider finishes updating access policies of a new version of a resource description via UI** |
| Given | I am authenticated as a Provider |
| and  | I have a role authorising the management of resource descriptions |
| and | I am creating a new resource description |
| When | I reach the step "Access policies" in the wizard |
| and | I have assigned or removed access policies to from the new resource description |
| Then | the updated access policies are assigned to the resource description I am updating |

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-14740 - A Provider updates the access policies of a new version of a Resource description](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-31543 - \[UI\] Provider sees the access policies carried over from the previous resource description version](Story-SIMPL-31543/README.md) (Story)
- 🔗 [SIMPL-31544 - \[UI\] Provider selects an access policy template in the new resource description version wizard](Story-SIMPL-31544/README.md) (Story)
- 🔗 [SIMPL-31545 - \[UI\] Provider fills in the access policy template parameters in the new resource description version wizard](Story-SIMPL-31545/README.md) (Story)
- 🔗 [SIMPL-31546 - \[UI\] Provider removes an access policy from the new resource description version](Story-SIMPL-31546/README.md) (Story)
- 🔗 [SIMPL-31547 - \[UI\] Provider saves the updated access policies on the new resource description version](Story-SIMPL-31547/README.md) (Story)

