<!--
key: SIMPL-31927
type: Epic
summary: "A Provider performs follow-up actions in case of non-compliance of the credit status of a usage contract [Extension federation]"
status: Defined
priority: Low
epic_name: "A Provider performs follow-up actions in case of non-compliance of the credit status of a usage contract [Extension federation]"
requirement_type: [Functional]
parents: [SIMPL-28468]
created: 2026-08-19
updated: 2026-12-01
-->

# SIMPL-31927 - A Provider performs follow-up actions in case of non-compliance of the credit status of a usage contract [Extension federation]

> **Trace:** [BP11 · SIMPL-27777](../../../README.md) (L0) › [SIMPL-28467](../../README.md) (L1) › [SIMPL-28468](../README.md) (L2) › SIMPL-31927 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider performs follow-up actions in case of non-compliance of the credit status of a usage contract \[Extension federation\]**

<!-- field: description -->
## Description

Testcases that demonstrate credit status checks in a federated environment:

- Add a resource to a federated catalogue with a contract clause 'Billing schema' with payment information point and payment decision point;
- Establish a usage contract between Provider and Consumer (Participants of different data spaces with established federation trust);
- Perform the scenario where the credit status is non-compliant;
- Confirm that the Provider and Consumer have received a notification about non-compliance of the credit status.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-28468 - A Provider performs follow-up actions in case of non-compliance of the credit status of a usage contract](../README.md) (L2 Requirement)

