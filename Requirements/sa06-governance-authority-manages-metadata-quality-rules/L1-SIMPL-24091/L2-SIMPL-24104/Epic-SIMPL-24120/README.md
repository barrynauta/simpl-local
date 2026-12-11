<!--
key: SIMPL-24120
type: Epic
summary: The Governance Authority notifies all Participants about detailed metadata quality and governance changes
status: In Progress
priority: Low
epic_name: The Governance Authority notifies all Participants about detailed metadata quality and governance changes
requirement_type: [Functional]
parents: [SIMPL-24104]
children: [SIMPL-28147]
created: 2026-02-17
updated: 2026-12-03
-->

# SIMPL-24120 - The Governance Authority notifies all Participants about detailed metadata quality and governance changes

> **Trace:** [SA06 · SIMPL-22696](../../../README.md) (L0) › [SIMPL-24091](../../README.md) (L1) › [SIMPL-24104](../README.md) (L2) › SIMPL-24120 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **The Governance Authority notifies all Participants about detailed metadata quality and governance changes**

<!-- field: description -->
## Description

**As a** Governance Authority,

**I want to** automatically notify all Participants about changes to the metadata quality and governance rules,

**so that** Participants are aware of changes in metadata quality calculation and classifications and their potential impact..

#### Acceptance Criteria

**Given** a set of metadata quality rules and metadata quality governance rules,

**When** a creation, update or delete of one of following metadata quality rules or metadata quality governance rules:

- Metadata quality scores;
- Metadata quality dimension;
- Links between metadata quality rules and metadata quality dimensions;
- Quality calculation weights of metadata quality rules;
- Quality calculation weight of metadata quality dimensions;
- Metadata quality classifications for the metadata quality overall score;
- Metadata quality classifications for a specific quality dimension;
- Quality score ranges for the metadata quality overall score;
- Quality score ranges for a specific quality classification;
- Metadata quality thresholds.

**Then** Simpl-Open notifies all Participants.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24104 - The Governance Authority notifies all Participants about changes to metadata quality and governance rules](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-28147 - Governance Authority notify all Participants about effective metadata quality and governance profile changes via Notification Service](Story-SIMPL-28147/README.md) (Story)

