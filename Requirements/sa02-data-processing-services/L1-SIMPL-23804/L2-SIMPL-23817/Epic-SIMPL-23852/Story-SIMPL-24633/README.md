<!--
key: SIMPL-24633
type: Story
summary: Participant writes different types of semi-structured and unstructured datasets to different storage systems
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
parents: [SIMPL-23852]
created: 2026-03-02
updated: 2026-12-01
-->

# SIMPL-24633 - Participant writes different types of semi-structured and unstructured datasets to different storage systems

> **Trace:** [SA02 · SIMPL-16072](../../../../README.md) (L0) › [SIMPL-23804](../../../README.md) (L1) › [SIMPL-23817](../../README.md) (L2) › [SIMPL-23852](../README.md) (Epic) › SIMPL-24633 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Participant

**I want to** write semi-structured or unstructured datasets to different storage systems (local storage or object storage) and formats (txt, JSON, XML, RDF) within Simpl-Open workflows

**So that** I can persist and share processed semi-structured or unstructured data as output for subsequent workflow steps or external systems.

**Acceptance Criteria**

**AC1. Participant writes semi-structured or unstructured data in supported formats**

**Given** a Participant has a workflow that includes a write operation step configured to store a dataset in txt, JSON, XML, or RDF format

**And** the Participant has produced a dataset during the workflow

**When** the workflow reaches the write operation

**Then** the dataset is successfully written in the configured output format

**And** the resulting file conforms to the selected format and is usable by downstream workflow steps or external systems.

**AC2. Participant writes semi-structured or unstructured datasets to different storage systems**

**Given** a target storage system supported by Simpl-Open (local storage or object storage)

**And** a workflow step configured to write a dataset to this storage system

**When** the write operation is executed

**Then** the dataset is saved to the configured storage location

**And** the stored data is accessible for subsequent workflow steps or external consumers.

**Technical Info**:

The following libraries will be used to implement the Dagster operations:

- lxml
- rdflib
- boto3

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-23852 - A Participant writes semi-structured and unstructured dataset](../README.md) (Epic)

