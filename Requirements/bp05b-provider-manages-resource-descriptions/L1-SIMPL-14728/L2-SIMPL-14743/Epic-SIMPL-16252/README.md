<!--
key: SIMPL-16252
type: Epic
summary: "A Provider updates the contract clauses, resulting in a new version of the resource description via UI"
status: Defined
priority: Low
epic_name: "A Provider updates the contract clauses, resulting in a new version of the resource description via UI"
requirement_type: [Functional]
business_process: [5_A_provider_adds_a_new_Resource_to_Dataspace]
parents: [SIMPL-14743]
children: [SIMPL-26274]
created: 2025-07-31
updated: 2026-12-01
-->

# SIMPL-16252 - A Provider updates the contract clauses, resulting in a new version of the resource description via UI

> **Trace:** [BP05B · SIMPL-10768](../../../README.md) (L0) › [SIMPL-14728](../../README.md) (L1) › [SIMPL-14743](../README.md) (L2) › SIMPL-16252 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **5_A_provider_adds_a_new_Resource_to_Dataspace**
>
> Epic Name: **A Provider updates the contract clauses, resulting in a new version of the resource description via UI**

<!-- field: description -->
## Description

| | |
| --- | --- |
| As a | Provider |
| I want | to update contract clauses resulting in a new version of the resource description  |
| So that | the terms and conditions for using and providing a resource are defined |

**Acceptance criteria:**

| Scenario | A Provider updates the contract clauses, resulting in a new version of the resource description via UI |
| --- | --- |
| Given | I am authenticated as a Provider end user |
| and | I have a role authorising the management of resource descriptions |
| and | I am creating a new version of a resource description |
| when | I reach the step "Contract clauses" in the wizard |
| then | the contract clauses attributes are prefilled with the values from the previous version |
| and | I can update the contents of the attributes. |

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-14743 - A Provider updates the set of contract clauses of a new version of a resource description](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-26274 - A Provider updates the contract clauses, resulting in a new version of the resource description via UI](Story-SIMPL-26274/README.md) (Story)

