<!--
key: SIMPL-2075
type: Epic
summary: Participant links data profiling results to resource description
status: Defined
priority: Low
epic_name: Participant links data profiling results to resource description
requirement_type: [Functional]
parents: [SIMPL-1622]
children: [SIMPL-25745]
created: 2024-07-04
updated: 2026-12-01
-->

# SIMPL-2075 - Participant links data profiling results to resource description

> **Trace:** [SA02 · SIMPL-16072](../../../README.md) (L0) › [SIMPL-24141](../../README.md) (L1) › [SIMPL-1622](../README.md) (L2) › SIMPL-2075 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **Participant links data profiling results to resource description**

<!-- field: description -->
## Description

As a **\_Data Provider\_**,

**I want** to associate data profiling results with a dataset resource description,

**so that** dataset quality characteristics can be made visible to Data Consumer during discovery, and evaluation.

**Acceptance Criteria**

Scenario**:** Profiling results are linked to a dataset resource description

- **Given** a Data Provider has profiled a dataset using a data profiling service,
- **When** the Data Provider manages a dataset resource description via UI or API,\
  **and** the Data Provider links the corresponding profiling results with the dataset resource description,
- **Then** Simpl-Open must link the profiling outputs to the corresponding dataset resource description as structured metadata,\
  **and** the Data Provider can retrieve the profiling results when searching the resource in the catalogue.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-1622 - A Participant profiles a dataset using statistical and column-based profiling](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-25745 - Provider links profiling and lineage report to dataset resource description](Story-SIMPL-25745/README.md) (Story)

