<!--
key: SIMPL-9903
type: Epic
summary: "A Participant retrieves logs, metrics and stored alerts for reporting"
status: Ready for validation and verification
priority: Medium
epic_name: "A Participant retrieves logs, metrics and stored alerts for reporting"
requirement_type: [Functional]
components: [Observability]
release: [Major Release Q2-2025]
parents: [SIMPL-18779]
created: 2025-01-22
updated: 2026-12-01
-->

# SIMPL-9903 - A Participant retrieves logs, metrics and stored alerts for reporting

> **Trace:** [BP12B · SIMPL-10777](../../../README.md) (L0) › [SIMPL-2932](../../README.md) (L1) › [SIMPL-18779](../README.md) (L2) › SIMPL-9903 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Participant retrieves logs, metrics and stored alerts for reporting**

<!-- field: description -->
## Description

**As** a Simpl-Open Participant,

**I want to** retrieve the raw and aggregated logs and metrics stored in the central logs repository and the alerts stored in the alert repository of the Simpl-Open agent via an API,

**so that** I can integrate this retrieved data into my existing reporting system (external to Simpl-Open) and analyse my Simpl-Open agent's services, components infrastructure or health anomalies and any critical events.

**Acceptance Criteria:**

**Given** I am an authenticated Participant

**And** I am authorised to export:

- logs and metrics from my agent's local log repository
- stored alerts from my agent's alert repository

**When** I send a request to the API to retrieve raw logs, aggregated logs and metrics, or alerts

**Then** Simpl-Open returns raw logs, aggregated logs and metrics, or alerts.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-18779 - A Participant retrieves logs and metrics for reporting](../README.md) (L2 Requirement)

