<!--
key: SIMPL-23848
type: Epic
summary: A Participant performs data harvesting
status: Defined
priority: Low
epic_name: A Participant performs data harvesting
requirement_type: [Functional]
parents: [SIMPL-23816]
created: 2026-02-10
updated: 2026-12-01
-->

# SIMPL-23848 - A Participant performs data harvesting

> **Trace:** [SA02 · SIMPL-16072](../../../README.md) (L0) › [SIMPL-23803](../../README.md) (L1) › [SIMPL-23816](../README.md) (L2) › SIMPL-23848 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Participant performs data harvesting**

<!-- field: description -->
## Description

| | |
| --- | --- |
| As a | Participant (Data Provider or Data Consumer) |
| I want to | include data harvesting tasks (such as web crawling, fetching and parsing HTML pages to extracting relevant content) within data processing workflows |
| So that |  I can define data harvesting workflows in a consistent and reusable way and make data available for further processing. |

**Acceptance criteria:**

**1. Acceptance Criteria - Gherkin**

**AC1. Use user-defined data harvesting service in data orchestration workflow**

**Given** I am an authenticated user of a participant

**And** I am authorised to create data orchestration workflows

**And** I have defined via code a data harvesting service following the documentation provided by Simpl-Open

**When** I create a data orchestration workflow via code

**Then** I can use my data harvesting service as a step in my workflow

**2. Acceptance Criteria - Informal**

- Simpl-Open includes open-source libraries for data harvesting
- Documentation is provided on how to use these to define a data harvesting service that can be used in a data orchestration workflow

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-23816 - A Participant harvests data for further processing](../README.md) (L2 Requirement)

