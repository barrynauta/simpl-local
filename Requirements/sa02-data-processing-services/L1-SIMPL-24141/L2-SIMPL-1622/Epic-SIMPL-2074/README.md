<!--
key: SIMPL-2074
type: Epic
summary: Participant profiles a dataset using data profiling service
status: Defined
priority: Low
epic_name: Participant profiles a dataset using data profiling service
requirement_type: [Functional]
parents: [SIMPL-1622]
children: [SIMPL-25743, SIMPL-25744]
created: 2024-07-04
updated: 2026-12-01
-->

# SIMPL-2074 - Participant profiles a dataset using data profiling service

> **Trace:** [SA02 · SIMPL-16072](../../../README.md) (L0) › [SIMPL-24141](../../README.md) (L1) › [SIMPL-1622](../README.md) (L2) › SIMPL-2074 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **Participant profiles a dataset using data profiling service**

<!-- field: description -->
## Description

As a ***Participant*** (Data Provider or Data Consumer),

**I want to** profile a dataset using the data profiling service provided by Simpl-Open,

**so that** I can analyse dataset structure, statistical characteristics, and completeness before publication, discovery, or consumption.

**Acceptance Criteria**

**Scenario:** Participant executes data profiling service

- **Given** the *Participant* has read access to the dataset,
- **When** the *Participant* executes the data profiling service via API,
- **Then** Simpl-Open must generate profiling outputs for the dataset describing dataset structure, statistical characteristics, and completeness indicators.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-1622 - A Participant profiles a dataset using statistical and column-based profiling](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-25743 - Workflow Data Profiling Execution](Story-SIMPL-25743/README.md) (Story)
- 🔗 [SIMPL-25744 - Profiling Workflow E2E Validation](Story-SIMPL-25744/README.md) (Story)

