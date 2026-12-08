<!--
key: SIMPL-23070
type: Epic
summary: Participant creates and configures custom dashboards for monitoring business events
status: Internal QA check
priority: Low
epic_name: Participant creates and configures custom dashboards for monitoring business events
requirement_type: [Functional]
business_process: [12_Management/Operations_of_the_Dataspace]
components: [Observability]
parents: [SIMPL-2917]
created: 2026-01-14
updated: 2026-12-01
-->

# SIMPL-23070 - Participant creates and configures custom dashboards for monitoring business events

> **Trace:** [BP12B · SIMPL-10777](../../../README.md) (L0) › [SIMPL-2918](../../README.md) (L1) › [SIMPL-2917](../README.md) (L2) › SIMPL-23070 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **12_Management/Operations_of_the_Dataspace**
>
> Epic Name: **Participant creates and configures custom dashboards for monitoring business events**

<!-- field: description -->
## Description

**As** a Simpl-Open Participant,

**I want to** create and configure custom dashboards for monitoring business logs, based on the raw and aggregated logs,

**so that** I can have personalised and detailed insights into my logged data about the business actions.

**Acceptance Criteria:**

**Scenario 1: Create and configure a new custom dashboard**

**Given** I am authenticated and authorised as Simpl-Open Participant,

**When** I access the monitoring dashboards,

**Then** I can create a new custom dashboard dedicated for monitoring business logs,

**and** I can configure that dashboard for the collected business logs by identifying the relevant ones, by defining aggregations on these and by defining specific visualisations based on the available functionalities.

**Scenario 2: Use a custom dashboard**

**Given** I am authenticated and authorised as Simpl-Open Participant,

**When** I access the monitoring functionality,

**and** the business logs are generated in my agent's central logs repository,

**Then** the previously created monitoring dashboard loads successfully,

**and** it visualises the generated business logs,

**and** it also presents indicators related to business actions,

**and** it provides basic interactive functionalities,

**and** the contents of the dashboard are updated regularly displaying new business logs.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2917 - A Participant creates and configures custom dashboards for monitoring](../README.md) (L2 Requirement)

