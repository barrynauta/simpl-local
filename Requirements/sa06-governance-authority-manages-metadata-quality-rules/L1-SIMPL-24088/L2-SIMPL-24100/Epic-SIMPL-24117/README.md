<!--
key: SIMPL-24117
type: Epic
summary: The Governance Authority updates a selected metadata quality governance rule via the UI and API
status: Defined
priority: Low
epic_name: The Governance Authority updates a selected metadata quality governance rule via the UI and API
requirement_type: [Functional]
parents: [SIMPL-24100]
children: [SIMPL-28144, SIMPL-28680]
created: 2026-02-17
updated: 2026-12-01
-->

# SIMPL-24117 - The Governance Authority updates a selected metadata quality governance rule via the UI and API

> **Trace:** [SA06 · SIMPL-22696](../../../README.md) (L0) › [SIMPL-24088](../../README.md) (L1) › [SIMPL-24100](../README.md) (L2) › SIMPL-24117 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **The Governance Authority updates a selected metadata quality governance rule via the UI and API**

<!-- field: description -->
## Description

**As a** Governance Authority,

**I want to** update a selected metadata quality governance rule via a UI or an API,

**so that** metadata quality governance remains aligned with approved policies and is correctly enforced in evaluation and publication processes.

A metadata quality governance rule defines the structure used to calculate and interpret metadata quality scores, including metadata quality dimensions, classifications, score ranges, and thresholds for both the overall score and individual dimensions.

#### Acceptance Criteria

**Given** I am authenticated as a Provider

**And** I am authorised to manage metadata quality governance rules

**When** I update a metadata quality governance rule, by performing one of following actions via UI or API:

- Update a metadata quality dimension, including the quality calculation weight for calculating the metadata quality overall score;
- Update a metadata quality classification for the metadata quality overall score;
- Update a metadata quality classification for a specific quality dimension;
- Update a quality score range for the metadata quality overall score;
- Update a quality score range for a specific quality classification;
- Update a metadata quality threshold.

**Then** Simpl-Open persists the updated metadata quality governance rule.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24100 - The Governance Authority updates a selected metadata quality governance rule](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-28144 - \[UI\] Governance Authority update metadata quality governance rules by publishing an updated Metadata Quality Profile](Story-SIMPL-28144/README.md) (Story)
- 🔗 [SIMPL-28680 - \[API\] Governance Authority update metadata quality governance rules by publishing an updated Metadata Quality Profile](Story-SIMPL-28680/README.md) (Story)

