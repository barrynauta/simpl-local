<!--
key: SIMPL-23834
type: Epic
summary: A Participant performs data normalisation
status: Defined
priority: Low
epic_name: A Participant performs data normalisation
requirement_type: [Functional]
parents: [SIMPL-23814]
children: [SIMPL-24345]
created: 2026-02-10
updated: 2026-12-01
-->

# SIMPL-23834 - A Participant performs data normalisation

> **Trace:** [SA02 · SIMPL-16072](../../../README.md) (L0) › [SIMPL-23802](../../README.md) (L1) › [SIMPL-23814](../README.md) (L2) › SIMPL-23834 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Participant performs data normalisation**

<!-- field: description -->
## Description

| | |
| --- | --- |
| As a | Participant (Data Provider or Data Consumer) |
| I want | to use the documentation and the reference implementations provided by Simpl-Open to design and implement data normalisation tasks (such as standardising date and time formats, normalising numeric values, and normalising geographic data) within data processing workflows, using existing open-source libraries and reusable services, |
| So that | I can define data cleansing workflows in a consistent and reusable way and make normalised data available for further processing. |

**Acceptance criteria:**

**1. Acceptance Criteria - Gherlik**

**AC1. Use user-defined data normalisation service in data orchestration workflow**

**Given** I am an authenticated user of a participant

**And** I am authorised to create data orchestration workflows

**And** I have defined via code a data normalisation service following the documentation provided by Simpl-Open

**When** I create a data orchestration workflow via coda

**Then** I can use my data normalisation service as a step in my workflow

**AC2. Participant reuses the normalisation service**

**Given** I am an authenticated user of a participant

**And** I am authorised to created data orchestration workflows

**And** a data normalisation service has been created and integrated in Simpl-Open

**When** I create a data orchestration workflow via code

**Then** I can use the data normalisation service as a step in my workflow

**2. Acceptance Criteria - Informal**

- Simpl-Open includes open-source libraries for data normalisation
- Documentation is provided on how to use these to define a data normalisation service that can be used in a data orchestration workflow

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-23814 - A Participant normalises data](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-24345 - Participant applies data normalisation operations to datasets](Story-SIMPL-24345/README.md) (Story)

