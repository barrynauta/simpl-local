<!--
key: SIMPL-16210
type: Epic
summary: Consumer validates signed usage contract
status: In Progress
priority: Low
epic_name: Consumer validates signed usage contract
requirement_type: [Functional]
business_process: [7_Consumers_establish_a_Contract_with_a_Provider]
parents: [SIMPL-16720]
children: [SIMPL-19927, SIMPL-21948]
created: 2025-07-30
updated: 2026-12-03
-->

# SIMPL-16210 - Consumer validates signed usage contract

> **Trace:** [BP07 · SIMPL-10770](../../../README.md) (L0) › [SIMPL-16721](../../README.md) (L1) › [SIMPL-16720](../README.md) (L2) › SIMPL-16210 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **7_Consumers_establish_a_Contract_with_a_Provider**
>
> Epic Name: **Consumer validates signed usage contract**

<!-- field: description -->
## Description

**Storycard**

| | |
| --- | --- |
| **As a** | Consumer |
| **I want** | to validate via UI or API, the signed usage contract received from the Provider, |
| **so that** | I can ensure that I have a valid usage contract properly signed by both parties for the consumption of a resource. |

**Acceptance criteria**

| | |
| --- | --- |
| **Given** | I am authenticated as Consumer, |
| **and** | I receive the usage contract signed by a Provider, |
| **and**  | I access via UI or API, the human-readable format of the usage contract, |
| **when** | I verify successfully that the usage contract is correctly signed by the Provider, |
| **and** | I validate successfully the signed contract against the original usage contract request, |
| **then** | the established usage contract becomes available for future reference and for initiating consumption of the related resource. |

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-16720 - A Consumer validates the signed usage contract](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-19927 - Consumer stores signed usage contract securely in digital wallet](Story-SIMPL-19927/README.md) (Story)
- 🔗 [SIMPL-21948 - Consumer validates the usage contract signed by the Provider](Story-SIMPL-21948/README.md) (Story)

