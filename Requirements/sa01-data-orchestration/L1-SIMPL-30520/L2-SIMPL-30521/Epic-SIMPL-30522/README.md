<!--
key: SIMPL-30522
type: Epic
summary: A Participant configures the execution target used for distributed workflow runs
status: Defined
priority: Low
epic_name: A Participant configures the execution target used for distributed workflow runs
requirement_type: [Functional]
parents: [SIMPL-30521]
children: [SIMPL-30451]
created: 2026-07-22
updated: 2026-12-01
-->

# SIMPL-30522 - A Participant configures the execution target used for distributed workflow runs

> **Trace:** [SA01 · SIMPL-16074](../../../README.md) (L0) › [SIMPL-30520](../../README.md) (L1) › [SIMPL-30521](../README.md) (L2) › SIMPL-30522 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Participant configures the execution target used for distributed workflow runs**

<!-- field: description -->
## Description

**As a** Participant

**I want to** configure the execution target for a workflow

**so that** the workflow can run either against an agent-integrated runtime or an externally hosted cluster without changing the orchestration logic.

**Acceptance Criteria**

**Given** I am authenticated as a Participant with permission to configure workflows

**When** I create or update a workflow

**Then** I can save the distribution model together with the execution target

**And** the execution target can represent either an agent-integrated runtime or an external participant-owned cluster

**And** the workflow remains executable only when the configured target is available.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-30521 - Participant configures the distributed execution](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-30451 - A Participant configures the execution target used for distributed workflow runs](Story-SIMPL-30451/README.md) (Story)

