<!--
key: SIMPL-935
type: Epic
summary: A Provider is supported in defining an access policy by a using policy template via API
status: In Progress
priority: Low
epic_name: A Provider is supported in defining an access policy by a using policy template via API
requirement_type: [Functional]
release: [Minor Release Q3-2024]
parents: [SIMPL-14733]
children: [SIMPL-2938, SIMPL-3546, SIMPL-31346, SIMPL-31347]
created: 2024-06-17
updated: 2026-12-04
-->

# SIMPL-935 - A Provider is supported in defining an access policy by a using policy template via API

> **Trace:** [BP05B · SIMPL-10768](../../../README.md) (L0) › [SIMPL-14688](../../README.md) (L1) › [SIMPL-14733](../README.md) (L2) › SIMPL-935 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider is supported in defining an access policy by a using policy template via API**

<!-- field: description -->
## Description

**As a** Provider

**I want to** be supported in defining an access policy through policy templates, by retrieving via API:

- the list of access policy templates;
- the details of an access policy template.

**so that** I can correctly and easily define access policies.

**Acceptance Criterion 1: Retrieve the list of predefined policy templates**

| | |
| --- | --- |
| **Scenario** | **A Provider supported in defining an access policy, by retrieving the list of access policy templates, via API** |
| **Given** | **I am authenticated as a Provider** |
| **and**  | **I have a role authorising the management of resource descriptions** |
| **When** | I request for the available access policy templates via an API |
| **Then** | Simpl-Open shall return all policy templates that can be used for defining the access policy. |

**Acceptance Criterion 2: Retrieve the details of a selected predefined policy template**

| | |
| --- | --- |
| **Scenario** | **A Provider supported in defining an access policy, by retrieving the details of an access policy template, via API** |
| **Given** | **I am authenticated as a Provider** |
| **and**  | **I have a role authorising the management of resource descriptions** |
| **When** | I request the details of an access policy template via an API |
| **Then** | Simpl-Open shall return the details of a policy template in a structured format that can be used for defining the access policy. |

**Acceptance Criterion 3: Provide predefined policy templates**

The Provider can use predefined policy templates to create policies. Simpl-Open will support the Provider by making predefined policy templates available and documentation on how to use them.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-14733 - A Provider assigns access policies to a new Resource description](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-2938 - API for Access Policy](Story-SIMPL-2938/README.md) (Story)
- 🔗 [SIMPL-3546 - \[API\] Access Policy multiple attributes per Permission](Story-SIMPL-3546/README.md) (Story)
- 🔗 [SIMPL-31346 - \[API\] Provider retrieves the list of access policy templates](Story-SIMPL-31346/README.md) (Story)
- 🔗 [SIMPL-31347 - \[API\] Provider retrieves the details of an access policy template](Story-SIMPL-31347/README.md) (Story)

