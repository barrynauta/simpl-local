<!--
key: SIMPL-23833
type: Epic
summary: A Participant performs data cleaning
status: In Progress
priority: Low
epic_name: A Participant performs data cleaning
requirement_type: [Functional]
parents: [SIMPL-23813]
children: [SIMPL-24334]
created: 2026-02-10
updated: 2026-12-01
-->

# SIMPL-23833 - A Participant performs data cleaning

> **Trace:** [SA02 · SIMPL-16072](../../../README.md) (L0) › [SIMPL-23802](../../README.md) (L1) › [SIMPL-23813](../README.md) (L2) › SIMPL-23833 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Participant performs data cleaning**

<!-- field: description -->
## Description

| | |
| --- | --- |
| As a | Participant (Data Provider or Data Consumer) |
| I want | to use the documentation and the reference implementations provided by Simpl-Open to design and implement data cleansing tasks (such as removing duplicate records, filling missing values, standardising categorical values, and correcting typos) within data processing workflows, using existing open-source libraries and reusable services, |
| So that | I can define data cleansing workflows in a consistent and reusable way and make cleaned data available for further processing. |

**Acceptance criteria:**

**1. Acceptance Criteria - Gherlik**

**AC1. Use user-defined data cleansing service in data orchestration workflow**

**Given** I am an authenticated user of a participant

**And** I am authorised to create data orchestration workflows

**And** I have defined via code a data cleansing service following the documentation provided by Simpl-Open

**When** I create a data orchestration workflow via code

**Then** I can use my data cleansing service as a step in my workflow

**AC2. Participant reuses the cleansing service**

**Given** I am an authenticated user of a participant

**And** I am authorised to created data orchestration workflows

**And** a data cleansing service has been created and integrated in Simpl-Open

**When** I create a data orchestration workflow via code

**Then** I can use the data cleansing service as a step in my workflow

**2. Acceptance Criteria - Informal**

- Simpl-Open includes open-source libraries for data cleaning
- Documentation is provided on how to use these to define a data cleaning service that can be used in a data orchestration workflow

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-23813 - A Participant cleanses data](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-24334 - Participant applies data cleaning operations to datasets](Story-SIMPL-24334/README.md) (Story)

