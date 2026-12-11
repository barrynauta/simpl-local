<!--
key: SIMPL-23079
type: Epic
summary: A Participant generates and sends alerts related to business events
status: Internal QA check
priority: Low
epic_name: A Participant generates and sends alerts related to business events
requirement_type: [Functional]
business_process: [12_Management/Operations_of_the_Dataspace]
components: [Observability]
parents: [SIMPL-2929]
created: 2026-01-14
updated: 2026-12-01
-->

# SIMPL-23079 - A Participant generates and sends alerts related to business events

> **Trace:** [BP12B · SIMPL-10777](../../../README.md) (L0) › [SIMPL-20061](../../README.md) (L1) › [SIMPL-2929](../README.md) (L2) › SIMPL-23079 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **12_Management/Operations_of_the_Dataspace**
>
> Epic Name: **A Participant generates and sends alerts related to business events**

<!-- field: description -->
## Description

**As a** Simpl-Open Participant,

**I want to**  generate and send alerts based on predefined monitoring business events rules,

**so that** I can ensure timely notification of critical events and anomalies.

**Acceptance Criteria:**

**Given** an alert is configured to occur based on conditions related to business events;

**and** a list of recipients for the alert is configured

**when** the condition of the alert occurs,

**then** Simpl-Open automatically generates an alert,

**and** the Simpl-Open notifies the specified recipients about the alert.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2929 - A Participant generates and sends alerts ](../README.md) (L2 Requirement)

