<!--
key: SIMPL-8662
type: Epic
summary: A Participant creates and configures custom dashboards for monitoring
status: Ready for validation and verification
priority: Low
epic_name: A Participant creates and configures custom dashboards for monitoring
requirement_type: [Functional]
business_process: [12_Management/Operations_of_the_Dataspace]
components: [Observability]
parents: [SIMPL-2917]
created: 2024-12-16
updated: 2026-12-01
-->

# SIMPL-8662 - A Participant creates and configures custom dashboards for monitoring

> **Trace:** [BP12B · SIMPL-10777](../../../README.md) (L0) › [SIMPL-2918](../../README.md) (L1) › [SIMPL-2917](../README.md) (L2) › SIMPL-8662 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **12_Management/Operations_of_the_Dataspace**
>
> Epic Name: **A Participant creates and configures custom dashboards for monitoring**

<!-- field: description -->
## Description

**As** a Simpl-Open Participant,

**I want to** create and configure custom dashboards for monitoring, based on the health checks, the raw and aggregated logs and metrics,

**so that** I can have personalised and detailed insights into my logged data, the infrastructure and data consumption, the usage of components, the health status of components and the business actions.

**Acceptance Criteria:**

**Scenario 1: Create and configure a new custom dashboard**

**Given** I am authenticated and authorised as Simpl-Open Participant,

**When** I access the monitoring dashboards,

**Then** I can create a new custom dashboard dedicated for monitoring,

**and** I can configure that dashboard for each type of collected data separately by identifying the relevant logs and metrics, by defining aggregations on these and by defining specific visualisations based on the available functionalities,

**and** I can identify the application components for which I want to perform health checks and visualise the result.

**Scenario 2: Use a custom dashboard**

**Given** I am authenticated and authorised as Simpl-Open Participant,

**When** I access the monitoring functionality,

**and** the logs and metrics and the health checks are generated from my agent's central logs repository,

**and** the Simpl-Open agent’s application component returns an "OK" or "NOK" answer,

**Then** the previously created monitoring dashboard loads successfully,

**and** it visualises the generated metrics, logs, and health check results,

**and** it also presents indicators related to business actions,

**and** it provides basic interactive functionalities,

**and** the contents of the dashboard are updated regularly displaying new metrics and logs as well as updated health check indicators.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2917 - A Participant creates and configures custom dashboards for monitoring](../README.md) (L2 Requirement)

