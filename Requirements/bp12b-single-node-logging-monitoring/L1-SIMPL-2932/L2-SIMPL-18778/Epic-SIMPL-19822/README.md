<!--
key: SIMPL-19822
type: Epic
summary: "A Participant exports a report created for their logs, metrics and stored alerts"
status: In Progress
priority: Low
epic_name: "A Participant exports a report created for their logs, metrics and stored alerts"
requirement_type: [Functional]
components: [Observability]
parents: [SIMPL-18778]
children: [SIMPL-8957]
created: 2025-10-22
updated: 2026-12-03
-->

# SIMPL-19822 - A Participant exports a report created for their logs, metrics and stored alerts

> **Trace:** [BP12B · SIMPL-10777](../../../README.md) (L0) › [SIMPL-2932](../../README.md) (L1) › [SIMPL-18778](../README.md) (L2) › SIMPL-19822 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Participant exports a report created for their logs, metrics and stored alerts**

<!-- field: description -->
## Description

**As** a Simpl-Open Participant,

**I want to** export a report created from:

- my logs and metrics on the resource consumption;
- business actions;
- the Simpl-Open agents usage and health;
- stored alerts.

**so that** I can have an exported report about the reported data reflecting the system health, the anomalies and critical events

**and** I can share the reflected insights to optimise performance across my infrastructure and applications.

**Acceptance Criteria:**

**Given** I am authenticated as Simpl-Open Participant,

**and** authorised to create and generate reports,

**When** I create a report or retrieve a previously created report,

**and** I initiate export of the created report via UI,

**Then** Simpl-Open successfully exports the created report

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-18778 - A Participant creates and exports reports](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-8957 - Export Kibana reports into PDF files](Story-SIMPL-8957/README.md) (Story)

