<!--
key: SIMPL-11279
type: Story
summary: Identify degradations on Agent Service Health Dashboard
status: Ready for DG Acceptance
priority: Medium
impact_on: Technical
to_integrate: "Yes"
components: [Observability]
release: [Major Release Q2-2025]
affected_release: [Major Release Q2-2025]
parents: [SIMPL-10742]
created: 2025-03-17
updated: 2026-12-01
-->

# SIMPL-11279 - Identify degradations on Agent Service Health Dashboard

> **Trace:** [BP12B · SIMPL-10777](../../../../README.md) (L0) › [SIMPL-2918](../../../README.md) (L1) › [SIMPL-2916](../../README.md) (L2) › [SIMPL-10742](../README.md) (Epic) › SIMPL-11279 (Story)
>
> **Story** · 🟢 **Developed** · Impact on: **Technical** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As an** IT Admin

**I want** a Agent Service Health Dashboard that provides a clear and concise overview of the current health and availability status of all SIMPL-Open agent services

**So that** I can quickly identify and respond to service outages or degradations.

**Acceptance criteria:**

**Scenario 1: Agent Service Health Dashboard overview**

**Given** I have access to the Agent Service Health Dashboard

**When** I am viewing the Agent Service Health Dashboard

**Then** I should see a list of all SIMPL-Open agent services.

**And** each agent service should display a clear visual indicator of its current health status (e.g., green for healthy, yellow for degraded, red for unhealthy).

**And** the Agent Service Health Dashboard should aggregate health check data from all agent services.

**And** the Agent Service Health Dashboard should provide a high-level overview of system health.

**And** the Agent Service Health Dashboard should show health trends over time.

**Scenario 2: Health degradation of an Agent component**

**Given** I have access to the Agent Service Health Dashboard

**When** a Agent component health is degraded

**Then** Agent Service Health Dashboard is reflecting the component health in real-time

**And** corresponding health component is turning red.

**Scenario 3: Permission**

**Given** I am an IT admin with the permission to monitor the health of my Simpl-Open Agent

**When** I try to see the Agent health

**Then** I have access to the Agent Service Health Dashboard.

**Scenario 4: Permission denied**

**Given** I am not an IT admin of my Simpl-Open Agent

**When** I try to see the Agent health

**Then** I get permission denied message from Agent Service Health Dashboard.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-10742 - A Participant uses pre-configured dashboards for monitoring](../README.md) (Epic)

