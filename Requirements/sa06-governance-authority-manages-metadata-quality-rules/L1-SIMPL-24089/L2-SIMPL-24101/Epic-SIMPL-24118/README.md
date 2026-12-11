<!--
key: SIMPL-24118
type: Epic
summary: The Governance Authority deletes a selected metadata quality governance rule via the UI and API
status: In Progress
priority: Low
epic_name: The Governance Authority deletes a selected metadata quality governance rule via the UI and API
requirement_type: [Functional]
parents: [SIMPL-24101]
children: [SIMPL-28145]
created: 2026-02-17
updated: 2026-12-03
-->

# SIMPL-24118 - The Governance Authority deletes a selected metadata quality governance rule via the UI and API

> **Trace:** [SA06 · SIMPL-22696](../../../README.md) (L0) › [SIMPL-24089](../../README.md) (L1) › [SIMPL-24101](../README.md) (L2) › SIMPL-24118 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **The Governance Authority deletes a selected metadata quality governance rule via the UI and API**

<!-- field: description -->
## Description

**As a** Governance Authority,

**I want to** delete a selected metadata quality governance rule via a UI or an API,

**so that** it is no longer applied.

#### Acceptance Criteria

**Given** I am authenticated as a Provider,

**And** I am authorised to manage metadata quality governance rules;

**When** I delete a selected metadata quality governance rule via UI or AP;

**Then** Simpl-Open removes the selected metadata quality governance rule,

**And** confirms the successful deletion of the rule.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24101 - The Governance Authority deletes a selected metadata quality governance rule](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-28145 - \[API Implementation\] Governance Authority delete a complete Metadata Quality Profile](Story-SIMPL-28145/README.md) (Story)

