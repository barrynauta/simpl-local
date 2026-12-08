<!--
key: SIMPL-31925
type: Epic
summary: "A Participant performs follow-up actions after an SLA breach [Extension federation]"
status: Defined
priority: Low
epic_name: "A Participant performs follow-up actions after an SLA breach [Extension federation]"
requirement_type: [Functional]
parents: [SIMPL-29136]
created: 2026-08-19
updated: 2026-12-01
-->

# SIMPL-31925 - A Participant performs follow-up actions after an SLA breach [Extension federation]

> **Trace:** [BP11 · SIMPL-27777](../../../README.md) (L0) › [SIMPL-28467](../../README.md) (L1) › [SIMPL-29136](../README.md) (L2) › SIMPL-31925 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Participant performs follow-up actions after an SLA breach \[Extension federation\]**

<!-- field: description -->
## Description

Testcases that demonstrate contract enforcement of SLAs in a federated environment:

- Add a resource to a federated catalogue with a a contract clause 'SLA' with information point;
- Establish a usage contract between Provider and Consumer (Participants of different data spaces with established federation trust);
- Perform an action that results in an SLA breach e.g. slow down response times;
- Confirm that the Provider and Consumer have received a notification about the SLA breach.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-29136 - A Participant performs follow-up actions after an SLA breach](../README.md) (L2 Requirement)

