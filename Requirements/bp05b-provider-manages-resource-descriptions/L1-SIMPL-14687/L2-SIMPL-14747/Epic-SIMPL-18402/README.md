<!--
key: SIMPL-18402
type: Epic
summary: The Governance Authority validates the syntax of the policies assigned to a new Resource description or a new version of a Resource Description
status: In Progress
priority: Low
epic_name: The Governance Authority validates the syntax of the policies assigned to a new Resource description or a new version of a Resource Description
requirement_type: [Functional]
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-14747]
children: [SIMPL-31674]
created: 2025-09-16
updated: 2026-12-03
-->

# SIMPL-18402 - The Governance Authority validates the syntax of the policies assigned to a new Resource description or a new version of a Resource Description

> **Trace:** [BP05B · SIMPL-10768](../../../README.md) (L0) › [SIMPL-14687](../../README.md) (L1) › [SIMPL-14747](../README.md) (L2) › SIMPL-18402 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **The Governance Authority validates the syntax of the policies assigned to a new Resource description or a new version of a Resource Description**

<!-- field: description -->
## Description

**As a** Governance Authority

**I want to** automatically validate the syntax of policies in a new resource description or a new version of a resource description

**so that** the published resource descriptions are consistent, reliable and compliant with pre-defined standards.

**Acceptance Criterion 1: Syntax validation access policies**

| | |
| --- | --- |
| Scenario | **The Governance Authority validates the syntax of the access policies assigned to a new resource description or a new version of a resource description** |
| When | I receive a new resource description or a new version of a resource description |
| and | the sender has the identity attributes to manage resource descriptions  |
| then | the syntax of the access policies of the resource description is automatically validated, which includes verifying the correct usage of action verbs and ODRL constraints. |

**Acceptance Criterion 2: Syntax validation usage policies**

| | |
| --- | --- |
| Scenario | **The Governance Authority validates the syntax of the usage policies assigned to a new resource description or a new version of a resource description** |
| When | I receive a new resource description or a new version of a resource description |
| and | the sender has the identity attributes to manage resource descriptions  |
| then | the syntax of the usage policies of the resource description is automatically validated. |

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-14747 - The Governance Authority validates the syntax of a new Resource description or a new version of a Resource Description](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-31674 - \[UI\] Provider sees the policy syntax validation outcome in the RD editor for new RD version](Story-SIMPL-31674/README.md) (Story)

