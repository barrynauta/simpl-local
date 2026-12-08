<!--
key: SIMPL-16198
type: Epic
summary: Provider verifies existence of a usage contract
status: Defined
priority: Low
epic_name: Provider verifies existence of a usage contract
requirement_type: [Functional]
business_process: [7_Consumers_establish_a_Contract_with_a_Provider]
components: [Contract Management]
parents: [SIMPL-16693]
children: [SIMPL-19824]
created: 2025-07-30
updated: 2026-12-01
-->

# SIMPL-16198 - Provider verifies existence of a usage contract

> **Trace:** [BP07 · SIMPL-10770](../../../README.md) (L0) › [SIMPL-16694](../../README.md) (L1) › [SIMPL-16693](../README.md) (L2) › SIMPL-16198 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **7_Consumers_establish_a_Contract_with_a_Provider**
>
> Epic Name: **Provider verifies existence of a usage contract**

<!-- field: description -->
## Description

**Storycard**

| | |
| --- | --- |
| **As a** | Provider |
| **I want**    | to verify if a Consumer does not have an active usage contract for the selected resource description from the data space catalogue, |
| **so that** | I can avoid that a second contract for the same Consumer and the resource description is created |

**Acceptance criterion 1 - A Consumer does not have an active usage contract for the requested resource**

| | |
| --- | --- |
| **Given** | I am authenticated as Provider |
| **and** | I receive a Consumer's usage contract request for a resource description, |
| **when** | I verify that Consumer does not have an active usage contract for the requested resource description, |
| **then** | the contract negotiation proceeds. |

**Acceptance criterion 2 - A Consumer already has an active usage contract for the requested resource**

| | |
| --- | --- |
| **Given** | I am authenticated as Provider |
| **and** | I receive a Consumer's usage contract request for a resource description |
| **and** | the Consumer already has an active usage contract for the requested resource |
| **when** | I verify if the Consumer has an active usage contract for the requested resource description |
| **then** | the Consumer is informed that the existing usage contract can be used for further consumption |

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-16693 - A Provider verifies existence of a usage contract](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-19824 - \[API\] - API to verify existing usage contract](Story-SIMPL-19824/README.md) (Story)

