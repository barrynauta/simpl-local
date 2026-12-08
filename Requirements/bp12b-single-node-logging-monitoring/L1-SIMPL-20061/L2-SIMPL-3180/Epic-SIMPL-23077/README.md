<!--
key: SIMPL-23077
type: Epic
summary: A Participant creates and configures alerts for business events
status: Internal QA check
priority: Low
epic_name: A Participant creates and configures alerts for business events
requirement_type: [Functional]
business_process: [12_Management/Operations_of_the_Dataspace]
components: [Observability]
parents: [SIMPL-3180]
created: 2026-01-14
updated: 2026-12-01
-->

# SIMPL-23077 - A Participant creates and configures alerts for business events

> **Trace:** [BP12B · SIMPL-10777](../../../README.md) (L0) › [SIMPL-20061](../../README.md) (L1) › [SIMPL-3180](../README.md) (L2) › SIMPL-23077 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **12_Management/Operations_of_the_Dataspace**
>
> Epic Name: **A Participant creates and configures alerts for business events**

<!-- field: description -->
## Description

**As a** Simpl-Open Participant,

**I want to** configure and manage alerting rules based on business activities,

**so that** I can be promptly informed of significant events and initiate the necessary evaluation and corrective actions to maintain reliability, performance, and compliance.

**Acceptance Criteria:**

**Given** I am authenticated and authorised as Simpl-Open Participant,

**When** I access the alerts generated for the business logs,

**Then** I can create a new alert or manage existing alerts to support monitoring business events,

**and** I can configure specific rules based on:

- business logs stored in the central logs repository;
- aggregation of those logs;

**and** I can select the intended recipients of the alert.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-3180 - A Participant creates and configures alerts](../README.md) (L2 Requirement)

