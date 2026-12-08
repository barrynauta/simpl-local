<!--
key: SIMPL-16199
type: Epic
summary: Provider creates the usage contract offer
status: In Progress
priority: Low
epic_name: Provider creates the usage contract offer
requirement_type: [Functional]
business_process: [7_Consumers_establish_a_Contract_with_a_Provider]
components: [Contract Management]
parents: [SIMPL-16695]
children: [SIMPL-19829, SIMPL-22678, SIMPL-22679]
created: 2025-07-30
updated: 2026-12-01
-->

# SIMPL-16199 - Provider creates the usage contract offer

> **Trace:** [BP07 · SIMPL-10770](../../../README.md) (L0) › [SIMPL-16697](../../README.md) (L1) › [SIMPL-16695](../README.md) (L2) › SIMPL-16199 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **7_Consumers_establish_a_Contract_with_a_Provider**
>
> Epic Name: **Provider creates the usage contract offer**

<!-- field: description -->
## Description

**Storycard**

| | |
| --- | --- |
| **As a** | Provider |
| **I want** | to create a usage contract offer based on the resource description for which it is requested, |
| **so that** | I can provide the Consumer a usage contract offer aligned with their request. |

**Acceptance criteria**

| | |
| --- | --- |
| **Given** | I am authenticated as Provider, |
| **and** | I receive the usage contract request from a Consumer,  |
| **and** | I validate successfully the usage contract request against the access policies, |
| **and** | I verify that Consumer does not have the existing usage contract for the selected resource description, |
| **when** | I create the machine-readable format of usage contract offer based on the Consumer's request |
| **then** | the created usage contract offer is ready to be provided to the Consumer. |

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-16695 - A Provider creates the usage contract offer](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-19829 - Provider creates the usage contract offer using Contract Manager API](Story-SIMPL-19829/README.md) (Story)
- 🔗 [SIMPL-22678 - Provider prepares a human-readable usage contract offer using Contract Manager](Story-SIMPL-22678/README.md) (Story)
- 🔗 [SIMPL-22679 - Provider calculates a hash of the human-readable usage contract using Contract Manager](Story-SIMPL-22679/README.md) (Story)

