<!--
key: SIMPL-24112
type: Epic
summary: A Provider consults detailed metadata quality scores for a specific resource description via the UI and API
status: Defined
priority: Low
epic_name: A Provider consults detailed metadata quality scores for a specific resource description via the UI and API
requirement_type: [Functional]
parents: [SIMPL-24095]
children: [SIMPL-28426, SIMPL-30586, SIMPL-30597]
created: 2026-02-17
updated: 2026-12-03
-->

# SIMPL-24112 - A Provider consults detailed metadata quality scores for a specific resource description via the UI and API

> **Trace:** [SA06 · SIMPL-22696](../../../README.md) (L0) › [SIMPL-24083](../../README.md) (L1) › [SIMPL-24095](../README.md) (L2) › SIMPL-24112 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider consults detailed metadata quality scores for a specific resource description via the UI and API**

<!-- field: description -->
## Description

**As** a Provider,

**I want to** consult detailed metadata quality scores for a specific resource description via a UI or an API,

**so that** I can understand the quality of my metadata per dimension and per rule and improve it where necessary.

#### Acceptance Criteria

**Given** I am authenticated as a Provider

**And** I have access rights to a specific resource description

**When** I request the detailed metadata quality scores for that specific resource description via UI or the API

**Then** Simpl-Open returns the following metadata quality information:

- The metadata quality score for each dimension;
- The metadata quality classification for each dimension;
- The metadata quality score of the individual metadata quality rules linked to a each dimension.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24095 - A Participant consults the details of the metadata quality scores of the resources they are associated with](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-28426 - \[UI\] Provider consult detailed metadata quality scores and full QAR for a specific resource description](Story-SIMPL-28426/README.md) (Story)
- 🔗 [SIMPL-30586 - \[BE\] \[API Implementation\] Retrieve Quality Assessment Record for Self-Description (XFSC-Catalogue)](Story-SIMPL-30586/README.md) (Story)
- 🔗 [SIMPL-30597 - \[BE\] \[API Implementation\] Retrieve Quality Assessment Record for Self-Description (xfsc-adv-search)](Story-SIMPL-30597/README.md) (Story)

