<!--
key: SIMPL-31926
type: Epic
summary: "A Participant performs the contract expiration actions [Extension federation]"
status: Defined
priority: Low
epic_name: "A Participant performs the contract expiration actions [Extension federation]"
requirement_type: [Functional]
parents: [SIMPL-29137]
created: 2026-08-19
updated: 2026-12-01
-->

# SIMPL-31926 - A Participant performs the contract expiration actions [Extension federation]

> **Trace:** [BP11 · SIMPL-27777](../../../README.md) (L0) › [SIMPL-28467](../../README.md) (L1) › [SIMPL-29137](../README.md) (L2) › SIMPL-31926 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Participant performs the contract expiration actions \[Extension federation\]**

<!-- field: description -->
## Description

Testcases that demonstrate contract expiration in a federated environment:

- Add a resource to a federated catalogue with a a contract clause 'Contract expiration' with expiration terms and expiration action to terminate the usage contract;
- Establish a usage contract between Provider and Consumer (Participants of different data spaces with established federation trust);
- Confirm that the expiration date of the usage contract is set based on the expiration terms;
- Confirm that the Provider and Consumer have received a notification at the moment of contract expiration;
- Confirm that the status of the usage contract is set to 'Terminated' at the moment of contract expiration.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-29137 - A Participant performs the contract expiration actions](../README.md) (L2 Requirement)

