<!--
key: SIMPL-936
type: Epic
summary: A Provider assigns access policies to a new resource description by using policy template via UI
status: In Progress
priority: Low
epic_name: A Provider assigns access policies to a new resource description by using policy template via UI
requirement_type: [Functional]
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-14733]
children: [SIMPL-493, SIMPL-2581, SIMPL-3545, SIMPL-31405, SIMPL-31406, SIMPL-31407, SIMPL-31433, SIMPL-31703]
created: 2024-06-17
updated: 2026-12-03
-->

# SIMPL-936 - A Provider assigns access policies to a new resource description by using policy template via UI

> **Trace:** [BP05B · SIMPL-10768](../../../README.md) (L0) › [SIMPL-14688](../../README.md) (L1) › [SIMPL-14733](../README.md) (L2) › SIMPL-936 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider assigns access policies to a new resource description by using policy template via UI**

<!-- field: description -->
## Description

**As a** Provider

**I want to** use, via UI, an access policy template to assign an access policy to a new resource description

**so that** I can ensure that the access to the new resource description and the underlying resource is aligned with my internal rules and obligations.

**Acceptance Criteria**

| | |
| --- | --- |
| Scenario | **A Provider assigns access policies by using a policy template to a new resource description via UI** |
| Given | I am authenticated as a Provider |
| and  | I have a role authorising the management of resource descriptions |
| and | I am creating a new resource description |
| When | I reach the step "Access policies" in the wizard |
| And | I retrieve the access policy templates |
| And | I select the access policy template I want to use |
| And | I fill in the parameters of the access policy template |
| Then | an access policy is created based on the selected access policy template and values I provided for the parameters |
| And | the created access policy is assigned to the resource description I am creating |

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-14733 - A Provider assigns access policies to a new Resource description](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-493 - UI for defining access policies](Story-SIMPL-493/README.md) (Story)
- 🔗 [SIMPL-2581 - Define Access Policy for the SD-Schema](Story-SIMPL-2581/README.md) (Story)
- 🔗 [SIMPL-3545 - \[UI\] Access Policy multiple attributes per Permission](Story-SIMPL-3545/README.md) (Story)
- 🔗 [SIMPL-31405 - \[UI\] Provider selects an access policy template in the resource description wizard](Story-SIMPL-31405/README.md) (Story)
- 🔗 [SIMPL-31406 - \[UI\] Provider fills in the access policy template parameters in the resource description wizard](Story-SIMPL-31406/README.md) (Story)
- 🔗 [SIMPL-31407 - \[UI\] Provider sees inline validation feedback for access policy template parameters](Story-SIMPL-31407/README.md) (Story)
- 🔗 [SIMPL-31433 - \[UI\] Provider adds an access policy to a new Resource Description](Story-SIMPL-31433/README.md) (Story)
- 🔗 [SIMPL-31703 - \[UI\] Provider removes an access policy from the new resource description](Story-SIMPL-31703/README.md) (Story)

