<!--
key: SIMPL-24113
type: Epic
summary: The Governance Authority defines the logic of a new metadata quality rule via the UI and API
status: In Progress
priority: Low
epic_name: The Governance Authority defines the logic of a new metadata quality rule via the UI and API
requirement_type: [Functional]
parents: [SIMPL-24096]
children: [SIMPL-27611, SIMPL-28654, SIMPL-33712]
created: 2026-02-17
updated: 2026-12-03
-->

# SIMPL-24113 - The Governance Authority defines the logic of a new metadata quality rule via the UI and API

> **Trace:** [SA06 · SIMPL-22696](../../../README.md) (L0) › [SIMPL-24084](../../README.md) (L1) › [SIMPL-24096](../README.md) (L2) › SIMPL-24113 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **The Governance Authority defines the logic of a new metadata quality rule via the UI and API**

<!-- field: description -->
## Description

**As a** Governance Authority,

**I want to** create a metadata quality rule via a UI or an API,

**so that** metadata quality scores are calculated consistently based on resource description properties and contribute to dimension quality scoring.

A metadata quality rule specifies a validation check against one or more properties within a resource description schema. Each rule is associated with a specific schema and contributes, with a defined weight, to the score of a metadata quality dimension. Each rule can be validated against a resource description of its assigned schema to determine whether it is fulfilled or violated.

#### Acceptance Criteria

**Given** I am authenticated as a Provider

**And** I am authorised to manage metadata quality rules

**When** I create a metadata quality rule via UI or AP by:

- Defining the logic that determines the quality score: The quality score is calculated based on the values of the properties from the resource description;
- Linking the metadata quality rule to a metadata quality dimension;
- Adding a quality calculation weight for calculating the dimension quality score.

**Then** Simpl-Open persists the metadata quality rule.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24096 - The Governance Authority defines the logic of a new metadata quality rule](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-27611 - \[UI\] Governance Authority create and manage metadata quality rules as dqv:Metric](Story-SIMPL-27611/README.md) (Story)
- 🔗 [SIMPL-28654 - \[API\] Governance Authority create and manage metadata quality rules as dqv:Metric](Story-SIMPL-28654/README.md) (Story)
- 🔗 [SIMPL-33712 - \[UI\] Governance Authority displays the Metadata Quality Profiles](Story-SIMPL-33712/README.md) (Story)

