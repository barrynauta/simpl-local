<!--
key: SIMPL-30564
type: Epic
summary: Simpl-Open enforces authorization before cluster selection or use
status: Defined
priority: Low
epic_name: Simpl-Open enforces authorization before cluster selection or use
requirement_type: [Functional]
parents: [SIMPL-30562]
created: 2026-07-22
updated: 2026-12-03
-->

# SIMPL-30564 - Simpl-Open enforces authorization before cluster selection or use

> **Trace:** [SA01 · SIMPL-16074](../../../README.md) (L0) › [SIMPL-30560](../../README.md) (L1) › [SIMPL-30562](../README.md) (L2) › SIMPL-30564 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **Simpl-Open enforces authorization before cluster selection or use**

<!-- field: description -->
## Description

**As a** Participant

**I want to** use only clusters I am authorized to access

**so that** I can avoid invalid targets and comply with access rules.

**Acceptance Criteria**

**Given** a workflow is configured with a target cluster

**When** the workflow run starts

**Then** Simpl-Open validates that the participant is authorized to use the target cluster

**And** only dispatches the workflow if authorization and connectivity checks succeed.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-30562 - Participant executes workflow on saved distribution configuration with pre-dispatch validation](../README.md) (L2 Requirement)

