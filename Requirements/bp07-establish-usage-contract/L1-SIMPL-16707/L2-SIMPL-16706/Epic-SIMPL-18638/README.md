<!--
key: SIMPL-18638
type: Epic
summary: Provider notifies Consumer about incorrectly signed usage contract offer
status: Defined
priority: Low
epic_name: Provider notifies Consumer about incorrectly signed usage contract offer
requirement_type: [Functional]
parents: [SIMPL-16706]
children: [SIMPL-21966]
created: 2025-09-23
updated: 2026-12-03
-->

# SIMPL-18638 - Provider notifies Consumer about incorrectly signed usage contract offer

> **Trace:** [BP07 · SIMPL-10770](../../../README.md) (L0) › [SIMPL-16707](../../README.md) (L1) › [SIMPL-16706](../README.md) (L2) › SIMPL-18638 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **Provider notifies Consumer about incorrectly signed usage contract offer**

<!-- field: description -->
## Description

**Storycard**

| | |
| --- | --- |
| **As a** | Provider |
| **I want** | to notify Consumer that usage contract offer is not correctly signed, |
| **so that** | I can ensure the Consumer is informed. |

**Acceptance criteria**

| | |
| --- | --- |
| **Given** | I am authenticated as Provider, |
| **and** | the usage contract offer after the Consumer's signing is available for my validation, |
| **and** | I access via UI or API, the human-readable format of the usage contract offer, |
| **when** | I verify that usage contract offer is not correctly signed by the Consumer, |
| **then** | I notify the Consumer that usage contract offer is not correctly signed. |

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-16706 - A Provider validates the signed usage contract offer](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-21966 - Provider notifies Consumer about incorrectly signed usage contract offer](Story-SIMPL-21966/README.md) (Story)

