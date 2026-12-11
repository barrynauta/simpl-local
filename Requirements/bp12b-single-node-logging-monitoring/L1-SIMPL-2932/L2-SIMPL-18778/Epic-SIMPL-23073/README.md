<!--
key: SIMPL-23073
type: Epic
summary: A Participant creates a report for their business logs and stored alerts
status: Internal QA check
priority: Low
epic_name: A Participant creates a report for their business logs and stored alerts
requirement_type: [Functional]
business_process: [12_Management/Operations_of_the_Dataspace]
components: [Observability]
parents: [SIMPL-18778]
created: 2026-01-14
updated: 2026-12-01
-->

# SIMPL-23073 - A Participant creates a report for their business logs and stored alerts

> **Trace:** [BP12B · SIMPL-10777](../../../README.md) (L0) › [SIMPL-2932](../../README.md) (L1) › [SIMPL-18778](../README.md) (L2) › SIMPL-23073 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **12_Management/Operations_of_the_Dataspace**
>
> Epic Name: **A Participant creates a report for their business logs and stored alerts**

<!-- field: description -->
## Description

**As** a Simpl-Open Participant,

**I want to** create a report based on the business actions;

**so that** I can analyse the reported data reflecting the business activities, and stored alerts.

**Acceptance Criteria:**

**Scenario 1: Create a report**

**Given** I am authenticated as Simpl-Open Participant,

**and** authorised to create and generate reports,

**When** I define the necessary configuration parameters (based on the reporting tool) such as a selection of business logs stored in the central logs repository or alerts stored in the alert repository, or an aggregation of these, a time range and filters on the selected logs, and the formatting parameters of the report,

**and** I initiate creation of the report via UI,

**Then** Simpl-Open successfully generates a report based on the provided configuration parameters.

**Scenario 2: Store the report**

**Given** I am authenticated as Simpl-Open Participant,

**and** authorised to create and generate reports,

**When** I created a report (Scenario 1)

**and** I save the report configuration via UI,

**Then** Simpl-Open stores the report configuration

**and** I can retrieve it for later usage and updates.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-18778 - A Participant creates and exports reports](../README.md) (L2 Requirement)

