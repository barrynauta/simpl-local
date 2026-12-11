<!--
key: SIMPL-9471
type: Epic
summary: A Participant creates and configures alerts
status: Internal QA check
priority: High
epic_name: A Participant creates and configures alerts
requirement_type: [Functional]
business_process: [12_Management/Operations_of_the_Dataspace]
components: [Observability]
release: [Major Release Q2-2025]
parents: [SIMPL-3180]
children: [SIMPL-10238]
created: 2025-01-14
updated: 2026-12-01
-->

# SIMPL-9471 - A Participant creates and configures alerts

> **Trace:** [BP12B · SIMPL-10777](../../../README.md) (L0) › [SIMPL-20061](../../README.md) (L1) › [SIMPL-3180](../README.md) (L2) › SIMPL-9471 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **12_Management/Operations_of_the_Dataspace**
>
> Epic Name: **A Participant creates and configures alerts**

<!-- field: description -->
## Description

**As a** Simpl-Open Participant,

**I want to** configure and manage alerting rules based on system health and performance indicators,

**so that** I can be promptly informed of significant events and initiate the necessary evaluation and corrective actions to maintain reliability, performance, and compliance.

**Acceptance Criteria:**

**Given** I am authenticated and authorised as Simpl-Open Participant,

**When** I access the alerts,

**Then** I can create a new alert or manage existing alerts to support monitoring needs,

**and** I can configure specific rules based on:

- logs and metrics stored in the central logs repository;
- aggregates of those logs and metrics;
- health checks for the application components;

**and** I can select the intended recipients of the alert.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-3180 - A Participant creates and configures alerts](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-10238 - System Administrator implement Alerting functionality for Elasticsearch Cluster](Story-SIMPL-10238/README.md) (Story)

