<!--
key: SIMPL-23836
type: Epic
summary: A Participant performs data quality checks
status: Defined
priority: Low
epic_name: A Participant performs data quality checks
requirement_type: [Functional]
parents: [SIMPL-23807]
children: [SIMPL-24636]
created: 2026-02-10
updated: 2026-12-01
-->

# SIMPL-23836 - A Participant performs data quality checks

> **Trace:** [SA02 · SIMPL-16072](../../../README.md) (L0) › [SIMPL-23799](../../README.md) (L1) › [SIMPL-23807](../README.md) (L2) › SIMPL-23836 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Participant performs data quality checks**

<!-- field: description -->
## Description

| | |
| --- | --- |
| As a | Participant (Data Provider or Data Consumer) |
| I want | to use the documentation and the reference implementations provided by Simpl-Open to design and implement data quality tasks  (such as data quality check and data quality gate) within data processing workflows, using existing open-source libraries and reusable services, |
| So that |  I can ensure that only high-quality, validated, and reliable data are made available for further processing, analysis, or publication. |

**Acceptance criteria:**

**1. Acceptance Criteria - Gherlik**

**AC1. Use user-defined data quality checks service in data orchestration workflow**

**Given** I am an authenticated user of a participant

**And** I am authorised to create data orchestration workflows

**And** I have defined via code a data quality checks service following the documentation provided by Simpl-Open

**When** I create a data orchestration workflow via code

**Then** I can use my a data quality checks service as a step in my workflow

**AC2. Participant reuses the data quality check service**

**Given** I am an authenticated user of a participant

**And** I am authorised to created data orchestration workflows

**And** a data quality check service has been created and integrated in Simpl-Open

**When** I create a data orchestration workflow via code

**Then** I can use the data quality check service as a step in my workflow

**AC2. Participant reuses the data quality gate service**

**Given** I am an authenticated user of a participant

**And** I am authorised to created data orchestration workflows

**And** a data quality gate service has been created and integrated in Simpl-Open

**When** I create a data orchestration workflow via code

**Then** I can use the data quality gate service as a step in my workflow

**2. Acceptance Criteria - Informal**

- Simpl-Open includes open-source libraries for data quality checks
- Documentation is provided on how to use these to define a data quality check service that can be used in a data orchestration workflow

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-23807 - A Participant performs data quality checks to ensure high-quality data](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-24636 - Participant applies data quality checks operations to datasets](Story-SIMPL-24636/README.md) (Story)

