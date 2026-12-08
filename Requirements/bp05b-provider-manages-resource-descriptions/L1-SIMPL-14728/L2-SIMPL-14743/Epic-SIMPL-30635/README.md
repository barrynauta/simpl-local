<!--
key: SIMPL-30635
type: Epic
summary: "A Provider removes contract clauses from a resource description via UI, resulting in a new version of the resource description"
status: Defined
priority: Low
epic_name: "A Provider removes contract clauses from a resource description via UI, resulting in a new version of the resource description"
requirement_type: [Functional]
business_process: [5_A_provider_adds_a_new_Resource_to_Dataspace]
parents: [SIMPL-14743]
children: [SIMPL-30641]
created: 2026-07-23
updated: 2026-12-03
-->

# SIMPL-30635 - A Provider removes contract clauses from a resource description via UI, resulting in a new version of the resource description

> **Trace:** [BP05B · SIMPL-10768](../../../README.md) (L0) › [SIMPL-14728](../../README.md) (L1) › [SIMPL-14743](../README.md) (L2) › SIMPL-30635 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **5_A_provider_adds_a_new_Resource_to_Dataspace**
>
> Epic Name: **A Provider removes contract clauses from a resource description via UI, resulting in a new version of the resource description**

<!-- field: description -->
## Description

| | |
| --- | --- |
| As a | Provider |
| I want | to remove contract clauses from a resource description, resulting in a new version of the resource description  |
| So that | the terms and conditions for using and providing a resource are updated |

**Acceptance criteria:**

| Scenario | A Provider removes contract clauses from a resource description via UI, resulting in a new version of the resource description |
| --- | --- |
| Given | I am authenticated as a Provider end user |
| and | I have a role authorising the management of resource descriptions |
| and | I am creating a new version of a resource description |
| when | I reach the step "Contract clauses" in the wizard |
| then | the contract clauses attributes are prefilled with the values from the previous version |
| and | I can remove contract clauses from the resource description |

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-14743 - A Provider updates the set of contract clauses of a new version of a resource description](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-30641 - A Provider removes contract clauses from a resource description via UI, resulting in a new version of the resource description](Story-SIMPL-30641/README.md) (Story)

