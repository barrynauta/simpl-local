<!--
key: SIMPL-23072
type: Epic
summary: A Participant retrieves business logs and stored alerts for reporting
status: Internal QA check
priority: Low
epic_name: A Participant retrieves business logs and stored alerts for reporting
requirement_type: [Functional]
business_process: [12_Management/Operations_of_the_Dataspace]
components: [Observability]
parents: [SIMPL-18779]
created: 2026-01-14
updated: 2026-12-01
-->

# SIMPL-23072 - A Participant retrieves business logs and stored alerts for reporting

> **Trace:** [BP12B · SIMPL-10777](../../../README.md) (L0) › [SIMPL-2932](../../README.md) (L1) › [SIMPL-18779](../README.md) (L2) › SIMPL-23072 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **12_Management/Operations_of_the_Dataspace**
>
> Epic Name: **A Participant retrieves business logs and stored alerts for reporting**

<!-- field: description -->
## Description

**As** a Simpl-Open Participant,

**I want to** retrieve the raw and aggregated business logs stored in the central logs repository and the alerts stored in the alert repository of the Simpl-Open agent via an API,

**so that** I can integrate this retrieved data into my existing reporting system (external to Simpl-Open) and analyse my Simpl-Open agent's anomalies and any critical events.

**Acceptance Criteria:**

**Given** I am an authenticated Participant

**And** I am authorised to export:

- business logs from my agent's local log repository
- stored alerts from my agent's alert repository

**When** I send a request to the API to retrieve raw and aggregated business logs, or alerts

**Then** Simpl-Open returns raw and aggregated business logs, or alerts.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-18779 - A Participant retrieves logs and metrics for reporting](../README.md) (L2 Requirement)

