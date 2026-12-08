<!--
key: SIMPL-23037
type: Epic
summary: A Participant uses pre-configured dashboards for monitoring business events
status: Internal QA check
priority: Low
epic_name: A Participant uses pre-configured dashboards for monitoring business events
requirement_type: [Functional]
business_process: [12_Management/Operations_of_the_Dataspace]
components: [Observability]
parents: [SIMPL-2916]
children: [SIMPL-12455]
created: 2026-01-13
updated: 2026-12-01
-->

# SIMPL-23037 - A Participant uses pre-configured dashboards for monitoring business events

> **Trace:** [BP12B · SIMPL-10777](../../../README.md) (L0) › [SIMPL-2918](../../README.md) (L1) › [SIMPL-2916](../README.md) (L2) › SIMPL-23037 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **12_Management/Operations_of_the_Dataspace**
>
> Epic Name: **A Participant uses pre-configured dashboards for monitoring business events**

<!-- field: description -->
## Description

**As** a Simpl-Open Participant,

**I want to** use pre-configured dashboards for monitoring business logs based on the raw and aggregated logs,

**so that** I can monitor the business actions based on the data presented in visual form on the pre-configured dashboards.

**Acceptance Criteria:**

**Given** I am authenticated and authorised as Simpl-Open Participant,

**When** I access the monitoring functionality,

**and** the logs are generated from my agent's central logs repository,

**Then** the pre-configured monitoring dashboard loads successfully,

**and** it visualises the generated business logs,

**and** it visualises the business actions,

**and** it provides basic interactive functionalities,

**and** the contents of the dashboard are updated regularly displaying new business logs.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2916 - A Participant uses pre-configured dashboards for monitoring](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-12455 - A Summary Overview Dashboard for Business Events for Business Admin](Story-SIMPL-12455/README.md) (Story)

