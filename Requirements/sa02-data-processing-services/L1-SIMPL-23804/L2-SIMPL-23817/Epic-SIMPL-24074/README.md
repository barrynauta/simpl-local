<!--
key: SIMPL-24074
type: Epic
summary: A Participant reads semi-structured and unstructured dataset
status: Defined
priority: Low
epic_name: A Participant reads semi-structured and unstructured dataset
requirement_type: [Functional]
parents: [SIMPL-23817]
children: [SIMPL-24634]
created: 2026-02-17
updated: 2026-12-01
-->

# SIMPL-24074 - A Participant reads semi-structured and unstructured dataset

> **Trace:** [SA02 · SIMPL-16072](../../../README.md) (L0) › [SIMPL-23804](../../README.md) (L1) › [SIMPL-23817](../README.md) (L2) › SIMPL-24074 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Participant reads semi-structured and unstructured dataset**

<!-- field: description -->
## Description

| | |
| --- | --- |
| As a | Participant (Data Provider or Data Consumer) |
| I want | to read semi-structured and unstructured data in the following formats such as txt, JSON, XML, RDF |
| So that | I can work with multiple data formats in Simpl-Open workflows. |

**Acceptance criteria:**

**AC1. Participant reads semi-structured and unstructured data**

**Given** a Participant has a workflow that includes a read operation step to read the dataset in txt, JSON, XML, or RDF format

**When** the Participant runs the workflow

**Then** the dataset is successfully parsed into an internal representation usable as input to downstream workflow steps

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-23817 - A Participant processes semi-structured and unstructured dataset types](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-24634 - Participant read different types of semi-structured and unstructured datasets from different storage systems](Story-SIMPL-24634/README.md) (Story)

