<!--
key: SIMPL-30563
type: Epic
summary: Simpl-Open executes a data orchestration workflow using the configured distribution model and execution cluster
status: Defined
priority: Low
epic_name: Simpl-Open executes a data orchestration workflow using the configured distribution model and execution cluster
requirement_type: [Functional]
parents: [SIMPL-30562]
created: 2026-07-22
updated: 2026-12-03
-->

# SIMPL-30563 - Simpl-Open executes a data orchestration workflow using the configured distribution model and execution cluster

> **Trace:** [SA01 · SIMPL-16074](../../../README.md) (L0) › [SIMPL-30560](../../README.md) (L1) › [SIMPL-30562](../README.md) (L2) › SIMPL-30563 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **Simpl-Open executes a data orchestration workflow using the configured distribution model and execution cluster**

<!-- field: description -->
## Description

**As a** Participant

**I want to** execute my workflows using the configured distribution model and execution cluster

**so that** execution remains regular, predictable, and aligned with the selected processing strategy.

**Acceptance Criteria**

**Given** a workflow configured with a distribution model and execution cluster

**When** the workflow starts

**Then** Simpl-Open automatically loads the workflow’s saved distribution model and execution cluster

**And** validates the connectivity and authorisation for that cluster

**And** dispatches execution only if validation succeeds.

**And** a workflow run is created using the resolved distribution model and the validated execution cluster from the saved workflow configuration.

**And** workflow run metadata is logged, including the distribution model and execution cluster used for dispatch.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-30562 - Participant executes workflow on saved distribution configuration with pre-dispatch validation](../README.md) (L2 Requirement)

