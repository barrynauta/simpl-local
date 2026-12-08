<!--
key: SIMPL-23852
type: Epic
summary: A Participant writes semi-structured and unstructured dataset
status: Defined
priority: Low
epic_name: A Participant writes semi-structured and unstructured dataset
requirement_type: [Functional]
parents: [SIMPL-23817]
children: [SIMPL-24633]
created: 2026-02-10
updated: 2026-12-01
-->

# SIMPL-23852 - A Participant writes semi-structured and unstructured dataset

> **Trace:** [SA02 · SIMPL-16072](../../../README.md) (L0) › [SIMPL-23804](../../README.md) (L1) › [SIMPL-23817](../README.md) (L2) › SIMPL-23852 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Participant writes semi-structured and unstructured dataset**

<!-- field: description -->
## Description

| | |
| --- | --- |
| As a | Participant (Data Provider or Data Consumer) |
| I want | to write semi-structured and unstructured data in the following formats such as txt, JSON, XML, RDF |
| So that | I can work with multiple data formats in Simpl-Open workflows. |

**Acceptance criteria:**

**AC1. Participant write semi-structured and unstructured data**

**Given** a Participant has a workflow that includes a write operation to write the dataset in TXT, JSON, XML, or RDF format

**When** the Participant runs the workflow

**Then** the dataset is successfully written to the configured storage location in the selected format.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-23817 - A Participant processes semi-structured and unstructured dataset types](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-24633 - Participant writes different types of semi-structured and unstructured datasets to different storage systems](Story-SIMPL-24633/README.md) (Story)

