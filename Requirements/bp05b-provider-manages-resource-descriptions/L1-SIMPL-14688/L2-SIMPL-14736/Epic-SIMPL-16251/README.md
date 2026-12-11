<!--
key: SIMPL-16251
type: Epic
summary: A Provider adds contract clauses to a new Resource description via UI
status: In Progress
priority: Low
epic_name: A Provider adds contract clauses to a new Resource description via UI
requirement_type: [Functional]
business_process: [5_A_provider_adds_a_new_Resource_to_Dataspace]
parents: [SIMPL-14736]
children: [SIMPL-26472, SIMPL-28815, SIMPL-28816, SIMPL-28846, SIMPL-29022, SIMPL-29049, SIMPL-29384, SIMPL-33065, SIMPL-33084]
created: 2025-07-31
updated: 2026-12-03
-->

# SIMPL-16251 - A Provider adds contract clauses to a new Resource description via UI

> **Trace:** [BP05B · SIMPL-10768](../../../README.md) (L0) › [SIMPL-14688](../../README.md) (L1) › [SIMPL-14736](../README.md) (L2) › SIMPL-16251 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **5_A_provider_adds_a_new_Resource_to_Dataspace**
>
> Epic Name: **A Provider adds contract clauses to a new Resource description via UI**

<!-- field: description -->
## Description

| | |
| --- | --- |
| As a | Provider |
| I want | to add contract clauses to a new resource description  |
| So that | the terms and conditions for using and providing a resource are defined |

**Acceptance criteria:**

| Scenario | A Provider adds contract clauses to a new Resource description via UI |
| --- | --- |
| Given | I am authenticated as a Provider end user  |
| and  | I have a role authorising the management of Resource Descriptions |
| and | I am creating a new resource description |
| when | I reach the step "Contract clauses" in the wizard |
| then | I can add contract clauses attributes to the new resource description. |

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-14736 - A Provider adds a set of contract clauses to a new resource description](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-26472 - A Provider adds a licence agreement to a new resource description via UI](Story-SIMPL-26472/README.md) (Story)
- 🔗 [SIMPL-28815 - A Provider adds a billing schema to a new resource description via UI](Story-SIMPL-28815/README.md) (Story)
- 🔗 [SIMPL-28816 - A Provider adds an SLA to a new resource description via UI](Story-SIMPL-28816/README.md) (Story)
- 🔗 [SIMPL-28846 - Store uploaded Contract Clauses documents and generate hash metadata](Story-SIMPL-28846/README.md) (Story)
- 🔗 [SIMPL-29022 - \[API\] - API to store Contract Clause document](Story-SIMPL-29022/README.md) (Story)
- 🔗 [SIMPL-29049 - \[API\] - API to retrieve Contract Clause document (xfsc-adv-search)](Story-SIMPL-29049/README.md) (Story)
- 🔗 [SIMPL-29384 - A Provider adds a generic contract clause to a new resource description via UI](Story-SIMPL-29384/README.md) (Story)
- 🔗 [SIMPL-33065 - \[UI\] Enable Contract Clauses Document Download in SDTooling UI](Story-SIMPL-33065/README.md) (Story)
- 🔗 [SIMPL-33084 - \[UI\] Enable Contract Clauses Document Download in CatalogueUI](Story-SIMPL-33084/README.md) (Story)

