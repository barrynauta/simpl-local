<!--
key: SIMPL-16206
type: Epic
summary: Provider validates signed usage contract offer
status: In Progress
priority: Low
epic_name: Provider validates signed usage contract offer
requirement_type: [Functional]
business_process: [7_Consumers_establish_a_Contract_with_a_Provider]
parents: [SIMPL-16706]
children: [SIMPL-19933]
created: 2025-07-30
updated: 2026-12-03
-->

# SIMPL-16206 - Provider validates signed usage contract offer

> **Trace:** [BP07 · SIMPL-10770](../../../README.md) (L0) › [SIMPL-16707](../../README.md) (L1) › [SIMPL-16706](../README.md) (L2) › SIMPL-16206 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **7_Consumers_establish_a_Contract_with_a_Provider**
>
> Epic Name: **Provider validates signed usage contract offer**

<!-- field: description -->
## Description

**Storycard**

| | |
| --- | --- |
| **As a** | Provider |
| **I want** | to validate via UI or API the Consumer's signature provided for the usage contract offer, |
| **so that** | I can only sign the usage contract offer which is correctly signed by a Consumer. |

**Acceptance criteria**

| | |
| --- | --- |
| **Given** | I am authenticated as Provider, |
| **and** | I receive the usage contract offer digitally signed by a Consumer, |
| **and**  | I access via UI or API, the human-readable format of the usage contract offer, |
| **when** | I validate successfully that the usage contract offer is correctly signed by the Consumer,  |
| **then** | I am allowed to digitally sign the usage contract offer. |

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-16706 - A Provider validates the signed usage contract offer](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-19933 - Provider Contract Manager to validate the usage contract offer signed by the Consumer](Story-SIMPL-19933/README.md) (Story)

