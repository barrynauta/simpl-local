<!--
key: SIMPL-23832
type: Epic
summary: A Participant uses analytics and visualisation tool provided by Simpl-Open
status: Defined
priority: Low
epic_name: A Participant uses analytics and visualisation tool provided by Simpl-Open
requirement_type: [Functional]
parents: [SIMPL-23806]
created: 2026-02-09
updated: 2026-12-01
-->

# SIMPL-23832 - A Participant uses analytics and visualisation tool provided by Simpl-Open

> **Trace:** [SA02 · SIMPL-16072](../../../README.md) (L0) › [SIMPL-23796](../../README.md) (L1) › [SIMPL-23806](../README.md) (L2) › SIMPL-23832 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Participant uses analytics and visualisation tool provided by Simpl-Open**

<!-- field: description -->
## Description

| | |
| --- | --- |
| As a | Participant (Data Provider or Data Consumer) |
| I want | Simpl-Open to make analytics and visualisation tool available within the Simpl-Open agent and support the connection of this tool to participant data sources outside Simpl-Open |
| So that | I can analyse and visualise my data within Simpl-Open |

**Acceptance criteria:**

**1. Acceptance Criteria - Gherlik**

**AC1. Analytics and visualisation tool availability**

**Given** Simpl-Open provides an analytics and visualisation tool within the Simpl-Open agent

**When** the Simpl-Open agent is deployed

**Then** the analytics and visualisation UI is available

**And** the participant is authorised to access the UI using T1 credentials

**AC2. Analytics and visualisation capabilities**

**Given** Simpl-Open provides an analytics and visualisation tool within the Simpl-Open agent

**And** the Simpl-Open agent is deployed

**And** the participant is authorised to access the tool

**When** the participant accesses the analytics and visualisation tool

**Then** the participant can explore datasets using the built-in query system

**And** the participant can create visualisation charts in the UI

**And** the participant can combine charts into interactive dashboards

**2. Acceptance Criteria - Informal**

- Documentation is provided describing how to connect the analytics and visualisation tool to an external dataset. The documentation enables participants to configure a connection to their external data sources.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-23806 - A Participant uses data analytics and visualisation tool provided by Simpl-Open](../README.md) (L2 Requirement)

