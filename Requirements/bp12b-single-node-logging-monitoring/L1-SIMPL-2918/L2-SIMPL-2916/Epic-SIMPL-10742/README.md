<!--
key: SIMPL-10742
type: Epic
summary: A Participant uses pre-configured dashboards for monitoring
status: In Progress
priority: Low
epic_name: A Participant uses pre-configured dashboards for monitoring
requirement_type: [Functional]
components: [Observability]
release: [Major Release Q2-2025]
parents: [SIMPL-2916]
children: [SIMPL-4646, SIMPL-4741, SIMPL-5928, SIMPL-11279, SIMPL-28986]
created: 2025-02-26
updated: 2026-12-03
-->

# SIMPL-10742 - A Participant uses pre-configured dashboards for monitoring

> **Trace:** [BP12B · SIMPL-10777](../../../README.md) (L0) › [SIMPL-2918](../../README.md) (L1) › [SIMPL-2916](../README.md) (L2) › SIMPL-10742 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Participant uses pre-configured dashboards for monitoring**

<!-- field: description -->
## Description

**As** a Simpl-Open Participant,

**I want to** use pre-configured dashboards for monitoring, based on the health checks, the raw and aggregated logs and metrics,

**so that** I can monitor the infrastructure and data consumption, the usage of components, the health status of components and the business actions based on the data presented in visual form on the pre-configured dashboards.

**Acceptance Criteria:**

**Given** I am authenticated and authorised as Simpl-Open Participant,

**When** I access the monitoring functionality,

**and** the logs and metrics and the health checks are generated from my agent's central logs repository,

**and** the Simpl-Open agent’s application component returns an "OK" or "NOK" answer,

**Then** the pre-configured monitoring dashboard loads successfully,

**and** it visualises the generated metrics, logs, and health check results,

**and** it visualises the business actions,

**and** it provides basic interactive functionalities,

**and** the contents of the dashboard are updated regularly displaying new metrics and logs as well as updated health check indicators.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2916 - A Participant uses pre-configured dashboards for monitoring](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-4646 - Create an Agent Usage Monitoring dashboard presenting system logs](Story-SIMPL-4646/README.md) (Story)
- 🔗 [SIMPL-4741 - Add Infrastructure Metrics to the Agent Usage Monitoring dashboard](Story-SIMPL-4741/README.md) (Story)
- 🔗 [SIMPL-5928 - Adjust agent usage monitoring dashboard based on user feedback](Story-SIMPL-5928/README.md) (Story)
- 🔗 [SIMPL-11279 - Identify degradations on Agent Service Health Dashboard](Story-SIMPL-11279/README.md) (Story)
- 🔗 [SIMPL-28986 - Create Security Logs Dashboard in Kibana](Story-SIMPL-28986/README.md) (Story)

