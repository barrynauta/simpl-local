<!--
key: SIMPL-27160
type: Epic
summary: "A Participant uses pre-configured dashboards for monitoring energy efficiency [Extension]"
status: In Progress
priority: Low
epic_name: "A Participant uses pre-configured dashboards for monitoring energy efficiency [Extension]"
requirement_type: [Functional]
parents: [SIMPL-2916]
children: [SIMPL-32789]
created: 2026-05-06
updated: 2026-12-03
-->

# SIMPL-27160 - A Participant uses pre-configured dashboards for monitoring energy efficiency [Extension]

> **Trace:** [BP12B · SIMPL-10777](../../../README.md) (L0) › [SIMPL-2918](../../README.md) (L1) › [SIMPL-2916](../README.md) (L2) › SIMPL-27160 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Participant uses pre-configured dashboards for monitoring energy efficiency \[Extension\]**

<!-- field: description -->
## Description

**As** a Simpl-Open Participant,

**I want to** use a pre-configured dashboard for monitoring energy efficiency, based on the raw and aggregated logs and metrics,

**so that** I can monitor the energy usage of my Simpl-Open agent based on the data presented in visual form on the pre-configured dashboard.

**Acceptance Criterion 1:**

**Given** I am authenticated and authorised as Simpl-Open Participant,

**When** I access the monitoring functionality,

**and** I select the pre-configured dashboard for monitoring energy efficiency,

**Then** the pre-configured monitoring dashboard loads successfully,

**and** it visualises the energy usage of my Simpl-Open agent,

**and** it provides basic interactive functionalities,

**and** the contents of the dashboard are updated regularly displaying the updated data.

**Acceptance Criterion 2:**

Participants can use a pre-defined dashboard for monitoring energy efficiency. The calculation is an estimate and depends on the specific setup of the underlying infrastructure where the Simpl-Open agent is deployed. Documentation will be provided on how to tune the energy usage calculation to the specific setup. For the moment, editing the energy usage calculation is disabled, but this can be extended in future developments of Simpl-Open.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2916 - A Participant uses pre-configured dashboards for monitoring](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-32789 - \[UI\] A Participant uses pre-configured dashboards for monitoring energy efficiency](Story-SIMPL-32789/README.md) (Story)

