<!--
key: SIMPL-961
type: Epic
summary: A Provider assigns usage policies to a new resource description by using policy template via UI
status: In Progress
priority: Low
epic_name: A Provider assigns usage policies to a new resource description by using policy template via UI
requirement_type: [Functional]
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-14734]
children: [SIMPL-424, SIMPL-31452, SIMPL-31453, SIMPL-31454, SIMPL-31455, SIMPL-31704]
created: 2024-06-17
updated: 2026-12-03
-->

# SIMPL-961 - A Provider assigns usage policies to a new resource description by using policy template via UI

> **Trace:** [BP05B · SIMPL-10768](../../../README.md) (L0) › [SIMPL-14688](../../README.md) (L1) › [SIMPL-14734](../README.md) (L2) › SIMPL-961 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider assigns usage policies to a new resource description by using policy template via UI**

<!-- field: description -->
## Description

**As a** Provider

**I want to** use, via UI, an usage policy template to assign an usage policy  to a new resource description

**so that** I can ensure that the usage of the underlying resource is aligned with my internal rules and obligations

**Acceptance Criteria**

| | |
| --- | --- |
| **Scenario** | **A Provider assigns usage policies by using policy template to a new resource description via UI** |
| Given | I am authenticated as a Provider |
| and  | I have a role authorising the management of resource descriptions |
| and | I am creating a new resource description |
| and | I reach the step "Usage policies" in the wizard |
| When | I retrieve the usage policy templates |
| And | I select the usage policy template I want to use |
| And | I fill in the parameters of the usage policy template |
| Then | a usage policy is created based on the selected usage policy template and values I provided for the parameters |
| And | the created usage policy is assigned to the resource description I am creating |

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-14734 - A Provider assigns usage policies to a new Resource description](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-424 - UI for definition of usage policies](Story-SIMPL-424/README.md) (Story)
- 🔗 [SIMPL-31452 - \[UI\] Provider selects a usage policy template in the resource description wizard](Story-SIMPL-31452/README.md) (Story)
- 🔗 [SIMPL-31453 - \[UI\] Provider fills in the usage policy template parameters in the resource description wizard](Story-SIMPL-31453/README.md) (Story)
- 🔗 [SIMPL-31454 - \[UI\] Provider sees inline validation feedback for usage policy template parameters](Story-SIMPL-31454/README.md) (Story)
- 🔗 [SIMPL-31455 - \[UI\] Provider adds a usage policy to a new Resource Description](Story-SIMPL-31455/README.md) (Story)
- 🔗 [SIMPL-31704 - \[UI\] Provider removes a usage policy from the new resource description](Story-SIMPL-31704/README.md) (Story)

