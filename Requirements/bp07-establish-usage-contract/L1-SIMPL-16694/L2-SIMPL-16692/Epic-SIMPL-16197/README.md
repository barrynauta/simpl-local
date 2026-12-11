<!--
key: SIMPL-16197
type: Epic
summary: Provider verifies the access policies
status: Defined
priority: Low
epic_name: Provider verifies the access policies
requirement_type: [Functional]
business_process: [7_Consumers_establish_a_Contract_with_a_Provider]
components: [Contract Management]
parents: [SIMPL-16692]
created: 2025-07-30
updated: 2026-12-01
-->

# SIMPL-16197 - Provider verifies the access policies

> **Trace:** [BP07 · SIMPL-10770](../../../README.md) (L0) › [SIMPL-16694](../../README.md) (L1) › [SIMPL-16692](../README.md) (L2) › SIMPL-16197 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **7_Consumers_establish_a_Contract_with_a_Provider**
>
> Epic Name: **Provider verifies the access policies**

<!-- field: description -->
## Description

**Storycard**

| | |
| --- | --- |
| **As a** | Provider |
| **I want** | to validate the usage contract request against the contracting access policies defined on the related resource description, |
| **so that** | I can only engage in a contract negotiation with a Consumer who is allowed to access the resource. |

**Acceptance criterion 1 - A Consumer complies with the access policies for the requested resource**

| | |
| --- | --- |
| **Given** | I am authenticated as Provider |
| **and** | I receive a Consumer's usage contract request for a resource description, |
| **when** | I validate successfully the contracting access policies defined for that resource description, against the Consumer's attributes and the other relevant information from the resource description |
| **then** | the contract negotiation proceeds. |

**Acceptance criterion 2 - A Consumer does not comply with the access policies for the requested resource**

| | |
| --- | --- |
| **Given** | I am authenticated as Provider |
| **and** | I receive a Consumer's usage contract request for a resource description |
| **and** | the Consumer does not comply with the access policies of the requested resource |
| **when** | I validate the contracting access policies defined for that resource description, against the Consumer's attributes and the other relevant information from the resource description |
| **then** | the Consumer is informed that the verification has failed |

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-16692 - A Provider verifies the access policies](../README.md) (L2 Requirement)

