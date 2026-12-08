<!--
key: SIMPL-24634
type: Story
summary: Participant read different types of semi-structured and unstructured datasets from different storage systems
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
parents: [SIMPL-24074]
created: 2026-03-02
updated: 2026-12-01
-->

# SIMPL-24634 - Participant read different types of semi-structured and unstructured datasets from different storage systems

> **Trace:** [SA02 · SIMPL-16072](../../../../README.md) (L0) › [SIMPL-23804](../../../README.md) (L1) › [SIMPL-23817](../../README.md) (L2) › [SIMPL-24074](../README.md) (Epic) › SIMPL-24634 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Participant (Data Provider or Data Consumer),

**I want to** read semi-structured or unstructured datasets from different storage systems (local storage or object storage) and formats (txt, JSON, XML, RDF) within Simpl-Open workflows

**So that** I can ingest and process semi-structured or unstructured data from multiple sources as input for subsequent workflow steps.

**Acceptance criteria:**

**AC1. Participant reads semi-structured or unstructured data from supported formats**

**Given** a Participant has a workflow that includes a read operation step to read a dataset in txt, JSON, XML or RDF format

**And** the dataset is available in a supported storage system (local storage or object storage)

**When** the Participant runs the workflow

**Then** the dataset is successfully read

**And** the dataset is converted into an internal representation usable as input for downstream workflow steps.

**AC2. Participant reads semi-structured or unstructured datasets from different storage systems**

**Given** a dataset stored in a supported storage system (local storage or object storage)

**And** a workflow step configured to read data from this storage system

**When** the read operation is executed

**Then** the dataset is retrieved from the configured storage location

**And** the dataset content is made available to the workflow for further processing.

**Technical Info**:

The following libraries will be used to implement the Dagster operations:

- lxml
- rdflib

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24074 - A Participant reads semi-structured and unstructured dataset](../README.md) (Epic)

