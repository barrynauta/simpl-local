<!--
key: SIMPL-24111
type: Epic
summary: A Participant consults the overall metadata quality scores for a specific resource description via UI and API
status: For DG Connect Review
priority: Low
epic_name: A Participant consults the overall metadata quality scores for a specific resource description via UI and API
requirement_type: [Functional]
parents: [SIMPL-24094]
children: [SIMPL-28441]
created: 2026-02-17
updated: 2026-12-03
-->

# SIMPL-24111 - A Participant consults the overall metadata quality scores for a specific resource description via UI and API

> **Trace:** [SA06 · SIMPL-22696](../../../README.md) (L0) › [SIMPL-24083](../../README.md) (L1) › [SIMPL-24094](../README.md) (L2) › SIMPL-24111 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Participant consults the overall metadata quality scores for a specific resource description via UI and API**

<!-- field: description -->
## Description

**As** a Participant,

**I want to** consult the overall metadata quality scores for a specific resource description via a UI or an API,

**so that** I can understand the quality of my metadata per dimension and per rule and improve it where needed.

#### Acceptance Criteria

**Given** I am authenticated as a Participant;

**And** I have access rights to a specific resource description;

**When** I request the overall metadata quality scores for that specific resource description via UI or the API;

**Then** Simpl-Open returns the following metadata quality information:

- The metadata quality overall score;
- The metadata quality classification for the metadata quality overall score.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24094 - A Participant consults the metadata quality scores of the resources they are associated with](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-28441 - \[UI\] Participant consult overall metadata quality score and categorization in search overview](Story-SIMPL-28441/README.md) (Story)

