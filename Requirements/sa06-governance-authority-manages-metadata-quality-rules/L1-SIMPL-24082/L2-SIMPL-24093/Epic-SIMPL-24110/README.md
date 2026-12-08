<!--
key: SIMPL-24110
type: Epic
summary: A Participant consults the metadata quality governance rules via the UI and API
status: Defined
priority: Low
epic_name: A Participant consults the metadata quality governance rules via the UI and API
requirement_type: [Functional]
parents: [SIMPL-24093]
children: [SIMPL-27794]
created: 2026-02-17
updated: 2026-12-03
-->

# SIMPL-24110 - A Participant consults the metadata quality governance rules via the UI and API

> **Trace:** [SA06 · SIMPL-22696](../../../README.md) (L0) › [SIMPL-24082](../../README.md) (L1) › [SIMPL-24093](../README.md) (L2) › SIMPL-24110 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Participant consults the metadata quality governance rules via the UI and API**

<!-- field: description -->
## Description

**As a** Participant,

**I want** to consult metadata quality governance rules via a UI or an API,

**so that** I can understand how metadata quality is governed, calculated, classified, and validated.

#### Acceptance Criteria

**Given** I am authenticated as a Participant

**When** I request metadata quality governance rules via the UI or the API

**Then** Simpl-Open returns the following metadata quality governance information:

-
  - The metadata quality dimensions and their underlying metadata quality rules;
  - The quality calculation weight of metadata quality dimensions;
  - The metadata quality classifications for the metadata quality overall score;
  - The metadata quality classifications for a specific quality dimension;
  - The quality score ranges for the metadata quality overall score;
  - The quality score ranges associated with a specific quality classification;
  - The metadata quality thresholds.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24093 - A Participant consults the metadata quality governance rules](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-27794 - \[UI\] Participant consult metadata quality governance rules from Metadata Quality Profile](Story-SIMPL-27794/README.md) (Story)

