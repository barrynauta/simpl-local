<!--
key: SIMPL-23835
type: Epic
summary: A Participant performs data aggregation
status: Defined
priority: Low
epic_name: A Participant performs data aggregation
requirement_type: [Functional]
parents: [SIMPL-23812]
children: [SIMPL-24348]
created: 2026-02-10
updated: 2026-12-01
-->

# SIMPL-23835 - A Participant performs data aggregation

> **Trace:** [SA02 · SIMPL-16072](../../../README.md) (L0) › [SIMPL-23801](../../README.md) (L1) › [SIMPL-23812](../README.md) (L2) › SIMPL-23835 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Participant performs data aggregation**

<!-- field: description -->
## Description

| | |
| --- | --- |
| As a | Participant (Data Provider or Data Consumer) |
| I want | to use the documentation and the reference implementations provided by Simpl-Open to design and implement data aggregation tasks  (such as grouping records by one or more keys and summarising values using metrics such as sum, average, count, or minimum/maximum) within data processing workflows, using existing open-source libraries and reusable services, |
| So that | I can define data aggregation workflows in a consistent and reusable way and make aggregated data available for further processing. |

**Acceptance criteria:**

**1. Acceptance Criteria - Gherlik**

**AC1. Use user-defined data aggregation service in data orchestration workflow**

**Given** I am an authenticated user of a participant

**And** I am authorised to create data orchestration workflows

**And** I have defined via code a data aggregation service following the documentation provided by Simpl-Open

**When** I create a data orchestration workflow via code

**Then** I can use my data aggregation service as a step in my workflow

**AC2. Participant reuses the aggregation service**

**Given** I am an authenticated user of a participant

**And** I am authorised to created data orchestration workflows

**And** a data aggregation service has been created and integrated in Simpl-Open

**When** I create a data orchestration workflow via code

**Then** I can use the data aggregation service as a step in my workflow

**2. Acceptance Criteria - Informal**

- Simpl-Open includes open-source libraries for data aggregation
- Documentation is provided on how to use these to define a data aggregation service that can be used in a data orchestration workflow

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-23812 - A Participant aggregates data to produce specific data views](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-24348 - Participant applies data aggregation operations to datasets](Story-SIMPL-24348/README.md) (Story)

