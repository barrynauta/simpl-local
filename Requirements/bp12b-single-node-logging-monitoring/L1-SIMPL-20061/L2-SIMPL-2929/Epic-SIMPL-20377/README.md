<!--
key: SIMPL-20377
type: Epic
summary: A Participant generates and sends alerts
status: Internal QA check
priority: Low
epic_name: A Participant generates and sends alerts
requirement_type: [Functional]
business_process: [12_Management/Operations_of_the_Dataspace]
components: [Observability]
parents: [SIMPL-2929]
children: [SIMPL-29268, SIMPL-29967]
created: 2025-11-05
updated: 2026-12-03
-->

# SIMPL-20377 - A Participant generates and sends alerts

> **Trace:** [BP12B · SIMPL-10777](../../../README.md) (L0) › [SIMPL-20061](../../README.md) (L1) › [SIMPL-2929](../README.md) (L2) › SIMPL-20377 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **12_Management/Operations_of_the_Dataspace**
>
> Epic Name: **A Participant generates and sends alerts**

<!-- field: description -->
## Description

**As a** Simpl-Open Participant,

**I want to**  generate and send alerts based on predefined monitoring rules,

**so that** I can ensure timely notification of critical events and anomalies.

**Acceptance Criteria:**

**Given** an alert is configured to occur based on conditions related to:

- the health of application components;
- business events;
- consumption of infrastructure resources;
- consumption of data or application resources;
- the use of the Simpl-Open agent.

**and** a list of recipients for the alert is configured

**when** the condition of the alert occurs,

**then** Simpl-Open automatically generates an alert,

**and** the Simpl-Open notifies the specified recipients about the alert.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2929 - A Participant generates and sends alerts ](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-29268 - Create a Notification Service](Story-SIMPL-29268/README.md) (Story)
- 🔗 [SIMPL-29967 - The predefined recipients of an alert receive a notification](Story-SIMPL-29967/README.md) (Story)

