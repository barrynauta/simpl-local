<!--
key: SIMPL-24116
type: Epic
summary: The Governance Authority creates a metadata quality governance rule via the UI and API
status: In Progress
priority: Low
epic_name: The Governance Authority creates a metadata quality governance rule via the UI and API
requirement_type: [Functional]
parents: [SIMPL-24099]
children: [SIMPL-27608, SIMPL-28648]
created: 2026-02-17
updated: 2026-12-03
-->

# SIMPL-24116 - The Governance Authority creates a metadata quality governance rule via the UI and API

> **Trace:** [SA06 · SIMPL-22696](../../../README.md) (L0) › [SIMPL-24087](../../README.md) (L1) › [SIMPL-24099](../README.md) (L2) › SIMPL-24116 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **The Governance Authority creates a metadata quality governance rule via the UI and API**

<!-- field: description -->
## Description

**As a** Governance Authority,

**I want to** create a metadata quality governance rule via a UI or an API,

**so that** metadata quality dimensions, classifications, score ranges, and thresholds (overall and per dimension) are formally defined and maintained, and the metadata quality overall score is calculated according to a governed structure.

A metadata quality governance rule defines the structure used to calculate and interpret metadata quality scores, including metadata quality dimensions, classifications, score ranges, and thresholds for both the overall score and individual dimensions.

#### Acceptance Criteria

**Given** I am authenticated as a Provider

**And** I am authorised to manage metadata quality governance rules

**When** I create a metadata quality governance rule, by performing one of following actions via UI or API:

- Create a new metadata quality dimension, including the quality calculation weight for calculating the metadata quality overall score;
- Create a new metadata quality classification for the metadata quality overall score;
- Create a new metadata quality classification for a specific quality dimension;
- Create a new quality score range for the metadata quality overall score;
- Create a new quality score range for a specific quality classification;
- Create a new metadata quality threshold.

**Then** Simpl-Open persists the metadata quality governance rule.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24099 - The Governance Authority creates a metadata quality governance rule](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-27608 - \[API\] Governance Authority create and manage Metadata Quality Governance Rules](Story-SIMPL-27608/README.md) (Story)
- 🔗 [SIMPL-28648 - \[UI\] Governance Authority create and manage Metadata Quality Governance Rules](Story-SIMPL-28648/README.md) (Story)

