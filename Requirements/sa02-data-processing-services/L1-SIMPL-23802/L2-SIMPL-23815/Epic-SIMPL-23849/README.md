<!--
key: SIMPL-23849
type: Epic
summary: A Participant performs data transformation
status: Defined
priority: Low
epic_name: A Participant performs data transformation
requirement_type: [Functional]
parents: [SIMPL-23815]
children: [SIMPL-24349]
created: 2026-02-10
updated: 2026-12-01
-->

# SIMPL-23849 - A Participant performs data transformation

> **Trace:** [SA02 · SIMPL-16072](../../../README.md) (L0) › [SIMPL-23802](../../README.md) (L1) › [SIMPL-23815](../README.md) (L2) › SIMPL-23849 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Participant performs data transformation**

<!-- field: description -->
## Description

| | |
| --- | --- |
| As a | Participant (Data Provider or Data Consumer) |
| I want | to use the documentation and the reference implementations provided by Simpl-Open to design and implement data transformation tasks  (such as filtering data based on specified conditions, pivoting or transposing data, and parsing unstructured or semi-structured data) within data processing workflows, using existing open-source libraries and reusable services, |
| So that |  I can define data transformation workflows in a consistent and reusable way and make transformed data available for further processing. |

**Acceptance criteria:**

**1. Acceptance Criteria - Gherlik**

**AC1. Use user-defined data transformation service in data orchestration workflow**

**Given** I am an authenticated user of a participant

**And** I am authorised to create data orchestration workflows

**And** I have defined via code a data transformation service following the documentation provided by Simpl-Open

**When** I create a data orchestration workflow via code

**Then** I can use my data transformation service as a step in my workflow

**AC2. Participant reuses the transformation service**

**Given** I am an authenticated user of a participant

**And** I am authorised to created data orchestration workflows

**And** a data transformation service has been created and integrated in Simpl-Open

**When** I create a data orchestration workflow via code

**Then** I can use the data transformation service as a step in my workflow

**2. Acceptance Criteria - Informal**

- Simpl-Open includes open-source libraries for data transformation
- Documentation is provided on how to use these to define a data transformation service that can be used in a data orchestration workflow

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-23815 - A Participant transforms data](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-24349 - Participant applies data filtering operation to datasets](Story-SIMPL-24349/README.md) (Story)

