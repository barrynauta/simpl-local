<!--
key: SIMPL-960
type: Epic
summary: A Provider is supported in defining a usage policy by using a policy template via API
status: In Progress
priority: Low
epic_name: A Provider is supported in defining a usage policy by using a policy template via API
requirement_type: [Functional]
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-14734]
children: [SIMPL-3241, SIMPL-31385, SIMPL-31386]
created: 2024-06-17
updated: 2026-12-03
-->

# SIMPL-960 - A Provider is supported in defining a usage policy by using a policy template via API

> **Trace:** [BP05B · SIMPL-10768](../../../README.md) (L0) › [SIMPL-14688](../../README.md) (L1) › [SIMPL-14734](../README.md) (L2) › SIMPL-960 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider is supported in defining a usage policy by using a policy template via API**

<!-- field: description -->
## Description

**As a** Provider

**I want to** be supported in defining a usage policy through policy templates, by retrieving via API

- the list of usage policy templates;
- the details of a usage policy template.

**so that** I can correctly and easily define usage policies.

**Acceptance Criterion 1: Retrieve the list of predefined policy templates**

| | |
| --- | --- |
| **Scenario** | **A Provider supported in defining a usage policy, by retrieving the list of usage policy templates, via API** |
| **Given** | **I am authenticated as a Provider** |
| **and**  | **I have a role authorising the management of resource descriptions** |
| **When** | I request for the available usage policy templates via an API |
| **Then** | Simpl-Open shall return all policy templates that can be used for defining the usage policy. |

**Acceptance Criterion 2: Retrieve the details of a selected predefined policy template**

| | |
| --- | --- |
| **Scenario** | **A Provider supported in defining a usage policy, by retrieving the details of a usage policy template, via API** |
| **Given** | **I am authenticated as a Provider** |
| **and**  | **I have a role authorising the management of resource descriptions** |
| **When** | I request the details of a usage policy template via an API |
| **Then** | Simpl-Open shall return the details of a policy template in a structured format that can be used for defining the usage policy. |

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-14734 - A Provider assigns usage policies to a new Resource description](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-3241 - API for Usage Policy](Story-SIMPL-3241/README.md) (Story)
- 🔗 [SIMPL-31385 - \[API\] Provider retrieves the list of usage policy templates](Story-SIMPL-31385/README.md) (Story)
- 🔗 [SIMPL-31386 - \[API\] Provider retrieves the details of a usage policy template](Story-SIMPL-31386/README.md) (Story)

