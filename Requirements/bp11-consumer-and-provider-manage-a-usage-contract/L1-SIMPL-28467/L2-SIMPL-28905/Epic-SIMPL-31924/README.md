<!--
key: SIMPL-31924
type: Epic
summary: "A Provider performs follow-up actions after a usage contract breach [Extension federation]"
status: Defined
priority: Low
epic_name: "A Provider performs follow-up actions after a usage contract breach [Extension federation]"
requirement_type: [Functional]
parents: [SIMPL-28905]
created: 2026-08-19
updated: 2026-12-01
-->

# SIMPL-31924 - A Provider performs follow-up actions after a usage contract breach [Extension federation]

> **Trace:** [BP11 · SIMPL-27777](../../../README.md) (L0) › [SIMPL-28467](../../README.md) (L1) › [SIMPL-28905](../README.md) (L2) › SIMPL-31924 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider performs follow-up actions after a usage contract breach \[Extension federation\]**

<!-- field: description -->
## Description

Testcases that demonstrate usage contract monitoring and enforcement in a federated environment:

- Add a resource to a federated catalogue with a usage policy with policy information point;
- Establish a usage contract between Provider and Consumer (Participants of different data spaces with established federation trust);
- Perform an action that breaches the usage policy e.g. request data transfer more then allowed according to the usage policy;
- Confirm that the Provider and Consumer have received a notification about the usage contract breach.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-28905 - A Provider performs follow-up actions after a usage contract breach](../README.md) (L2 Requirement)

