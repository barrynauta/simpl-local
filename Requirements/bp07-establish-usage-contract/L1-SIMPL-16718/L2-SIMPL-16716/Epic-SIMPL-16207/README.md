<!--
key: SIMPL-16207
type: Epic
summary: Provider signs the usage contract offer
status: In Progress
priority: Low
epic_name: Provider signs the usage contract offer
requirement_type: [Functional]
business_process: [7_Consumers_establish_a_Contract_with_a_Provider]
parents: [SIMPL-16716]
children: [SIMPL-19934]
created: 2025-07-30
updated: 2026-12-01
-->

# SIMPL-16207 - Provider signs the usage contract offer

> **Trace:** [BP07 · SIMPL-10770](../../../README.md) (L0) › [SIMPL-16718](../../README.md) (L1) › [SIMPL-16716](../README.md) (L2) › SIMPL-16207 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **7_Consumers_establish_a_Contract_with_a_Provider**
>
> Epic Name: **Provider signs the usage contract offer**

<!-- field: description -->
## Description

**Storycard**

| | |
| --- | --- |
| **As a** | Provider |
| **I want** | to digitally sign the usage contract offer that is already signed by the Consumer, |
| **so that** | the usage contract creation process can proceed transparently with my agreement. |

**Acceptance criteria**

| | |
| --- | --- |
| **Given** | I am authenticated as Provider, |
| **and** | I receive the usage contract offer signed by the Consumer, |
| **and** | I access via UI or API, the human-readable format of the usage contract offer, |
| **when** | I validate successfully the Consumer's signature associated with the usage contract offer, |
| **then** | I can digitally sign that usage contract offer. |

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-16716 - A Provider signs the usage contract offer](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-19934 - Provider signs the received contract previously signed by the Consumer](Story-SIMPL-19934/README.md) (Story)

