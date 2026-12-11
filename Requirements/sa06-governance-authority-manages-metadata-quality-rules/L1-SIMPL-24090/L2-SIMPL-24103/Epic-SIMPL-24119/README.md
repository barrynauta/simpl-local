<!--
key: SIMPL-24119
type: Epic
summary: The Governance Authority recalculates and stores metadata quality scores and classifications after rule changes
status: In Progress
priority: Low
epic_name: The Governance Authority recalculates and stores metadata quality scores and classifications after rule changes
requirement_type: [Functional]
parents: [SIMPL-24103]
children: [SIMPL-28410]
created: 2026-02-17
updated: 2026-12-03
-->

# SIMPL-24119 - The Governance Authority recalculates and stores metadata quality scores and classifications after rule changes

> **Trace:** [SA06 · SIMPL-22696](../../../README.md) (L0) › [SIMPL-24090](../../README.md) (L1) › [SIMPL-24103](../README.md) (L2) › SIMPL-24119 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **The Governance Authority recalculates and stores metadata quality scores and classifications after rule changes**

<!-- field: description -->
## Description

**As a** Governance Authority,

**I want to** automatically calculate the metadata quality scores and classifications and store them as metadata of the related resource description,

**so that** the quality scores and classifications of resource descriptions remain consistent with the currently valid rules.

#### Acceptance Criteria

**Given** metadata quality rules or metadata quality governance rules are created, updated, or deleted;

**When** the change becomes effective;

**Then** Simpl-Open automatically calculates the following metadata quality scores and classifications of each resource description and store them as metadata of the related resource description;

- The metadata quality score for each dimension;
- The metadata quality classification for each dimension;
- The metadata quality overall score;
- The metadata quality classification for the metadata quality overall score.

**And** Simpl-Open stores the calculated metadata quality information as metadata of the resource description.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24103 - The Governance Authority calculates and stores the metadata quality scores and classifications when the underlying metadata quality rules are changed](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-28410 - Governance Authority trigger asynchronous recalculation after new profile version activation](Story-SIMPL-28410/README.md) (Story)

