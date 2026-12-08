<!--
key: SIMPL-16208
type: Epic
summary: Provider stores signed usage contract
status: In Progress
priority: Low
epic_name: Provider stores signed usage contract
requirement_type: [Functional]
business_process: [7_Consumers_establish_a_Contract_with_a_Provider]
parents: [SIMPL-16717]
children: [SIMPL-5297, SIMPL-19938]
created: 2025-07-30
updated: 2026-12-01
-->

# SIMPL-16208 - Provider stores signed usage contract

> **Trace:** [BP07 · SIMPL-10770](../../../README.md) (L0) › [SIMPL-16718](../../README.md) (L1) › [SIMPL-16717](../README.md) (L2) › SIMPL-16208 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **7_Consumers_establish_a_Contract_with_a_Provider**
>
> Epic Name: **Provider stores signed usage contract**

<!-- field: description -->
## Description

**Storycard**

| | |
| --- | --- |
| **As a** | Provider |
| **I want** | to store the signed usage contract, |
| **so that** | the signed usage contract can be saved in the machine-readable format, locally in a secure location and used for the future reference. |

**Acceptance criteria**

| | |
| --- | --- |
| **Given** | I am authenticated as Provider, |
| **and** | I receive a usage contract offer signed by Consumer, |
| **when** | I digitally sign that usage contract offer, |
| **then** | the signed usage contract is stored in the machine-readable format in a secure location, |

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-16717 - A Provider stores the signed usage contract](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-5297 - Store Usage Contract](Story-SIMPL-5297/README.md) (Story)
- 🔗 [SIMPL-19938 - Provider stores signed usage contract securely in digital wallet](Story-SIMPL-19938/README.md) (Story)

