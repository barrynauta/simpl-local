<!--
key: SIMPL-25371
type: Epic
summary: The Governance Authority provides feedback to a Provider about syntax validation errors of a policy
status: In Progress
priority: Low
epic_name: The Governance Authority provides feedback to a Provider about syntax validation errors of a policy
requirement_type: [Functional]
business_process: [5_A_provider_adds_a_new_Resource_to_Dataspace]
components: [Resource Offering Editor]
parents: [SIMPL-14748]
children: [SIMPL-31640]
created: 2026-03-24
updated: 2026-12-03
-->

# SIMPL-25371 - The Governance Authority provides feedback to a Provider about syntax validation errors of a policy

> **Trace:** [BP05B · SIMPL-10768](../../../README.md) (L0) › [SIMPL-14687](../../README.md) (L1) › [SIMPL-14748](../README.md) (L2) › SIMPL-25371 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **5_A_provider_adds_a_new_Resource_to_Dataspace**
>
> Epic Name: **The Governance Authority provides feedback to a Provider about syntax validation errors of a policy**

<!-- field: description -->
## Description

**As a** Governance Authority

**I want to** provide feedback to a Provider about invalid syntax of a policy in a resource description

**so that** the Provider can correct the errors.

**Acceptance Criterion 1: Provide feedback about syntax validation errors of an access policies**

| | |
| --- | --- |
| Scenario | The Governance Authority provides feedback to a Provider about syntax validation errors of an access policy (Syntax validation - negative case) |
| Given | I have received a new resource description or a new version of a resource description with invalid syntax of an access policy |
| When | the syntax of this policy in the resource description is automatically checked |
| Then | a feedback about invalid syntax of the access policy is sent to the Provider with details |

**Acceptance Criterion 2: Provide feedback about syntax validation errors of a usage policies**

| | |
| --- | --- |
| Scenario | The Governance Authority provides feedback to a Provider about syntax validation errors of an usage policy (Syntax validation - negative case) |
| Given | I have received a new resource description or a new version of a resource description with invalid syntax of a usage policy |
| When | the syntax of this policy in the resource description is automatically checked |
| Then | a feedback about invalid syntax of the usage policy is sent to the Provider with details |

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-14748 - The Governance Authority provides feedback to a Provider about syntax validation errors](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-31640 - \[API\] The Governance Authority provides feedback to a Provider about policy syntax validation errors](Story-SIMPL-31640/README.md) (Story)

