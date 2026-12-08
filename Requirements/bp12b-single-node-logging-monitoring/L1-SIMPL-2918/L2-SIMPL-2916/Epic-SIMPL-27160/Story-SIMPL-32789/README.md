<!--
key: SIMPL-32789
type: Story
summary: "[UI] A Participant uses pre-configured dashboards for monitoring energy efficiency"
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
parents: [SIMPL-27160]
created: 2026-09-08
updated: 2026-12-03
-->

# SIMPL-32789 - [UI] A Participant uses pre-configured dashboards for monitoring energy efficiency

> **Trace:** [BP12B · SIMPL-10777](../../../../README.md) (L0) › [SIMPL-2918](../../../README.md) (L1) › [SIMPL-2916](../../README.md) (L2) › [SIMPL-27160](../README.md) (Epic) › SIMPL-32789 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As** a Simpl-Open Participant,

**I want to** use a preconfigured dashboard showing the estimated energy efficiency of each node running my Simpl-Open agent,

**so that** I can monitor node workload and its estimated power usage over time.

**Acceptance Criteria:**

**Given** I am authenticated and authorised as Simpl-Open Participant in Kibana UI,

**When** I open the preconfigured energy-efficiency dashboard,

**Then** the dashboard loads successfully,

**And** it displays for each monitored node:

- The five-minute load average.
- The normalised five-minute load.
- The estimated power based on the approved equation:
  - system.load.norm.5 = system.load.5 / number of CPU cores
- The estimated power on a timeline.

**And** the dashboard identifies the values as estimates rather than direct measurements,

**And** I can select the time range and filter by node,

**And** the dashboard regularly refreshes using newly collected metrics.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-27160 - A Participant uses pre-configured dashboards for monitoring energy efficiency \[Extension\]](../README.md) (Epic)

