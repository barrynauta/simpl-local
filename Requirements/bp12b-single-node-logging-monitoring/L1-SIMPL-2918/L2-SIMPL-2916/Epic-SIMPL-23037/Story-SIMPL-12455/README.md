<!--
key: SIMPL-12455
type: Story
summary: A Summary Overview Dashboard for Business Events for Business Admin
status: Ready for DG Acceptance
priority: High
impact_on: Technical
to_integrate: "Yes"
components: [Observability]
release: [Major Release Q2-2025]
affected_release: [Major Release Q2-2025]
parents: [SIMPL-23037]
created: 2025-04-22
updated: 2026-12-01
-->

# SIMPL-12455 - A Summary Overview Dashboard for Business Events for Business Admin

> **Trace:** [BP12B · SIMPL-10777](../../../../README.md) (L0) › [SIMPL-2918](../../../README.md) (L1) › [SIMPL-2916](../../README.md) (L2) › [SIMPL-23037](../README.md) (Epic) › SIMPL-12455 (Story)
>
> **Story** · 🟢 **Developed** · Impact on: **Technical** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As an** IT or Business Admin, **I want** to use a Summary Overview Dashboard for Business Events, **so that** I can get a 360° view of the business activities in Simpl.

**Problem statement:**

Currently we do have business dashboard implemented in Kibana. These dashboard displays all types of business logs on the same charts. The feedback we received from the client after the demo was that we should build a drill-down capability to allow more detailed views. Due to Kibana limitation we are unable to implement it as we can have only one drill down configured per dashboard. Therefore to have drill down per business process we need to have per BP dashboard acting as entry points.

**Description:**

Create a centralized, read-only dashboard aggregating key business event metrics from major Simpl-Open functional areas (e.g., contract management, invoicing, data transfer, onboarding). The dashboard aims to provide a high-level, performant, and intuitive view of system-wide activities using KPIs, charts, and graphs. It will include time range filtering and access control, implemented using Kibana or another approved visualization tool.

The summary dashboard should contain a single chart for a key metric for each business process (1060 - Business Processes - SIMPL - Confluence). For example, for BP06, there should be a chart of the dashboard representing the total amount of Catalog Searches performed over time visualized as a trend line. This includes:

- Dataspace setup and configuration (BP1-2)
- Onboarding new dataspace participant (BP3)
- CRUD operations on data (BP5)
- Catalog Searches (BP6)
- Contract establishment (BP7)
- Infra consumption (BP8)
- Data consumption (BP9)

**Acceptance Criteria:**

**Scenario: Displaying aggregated business event data**

**Given** a user with appropriate permissions accesses the Business Events Overview Dashboard

**When** the Business Events Overview Dashboard loads

**Then** it displays aggregated data from all core metrics for each BPs (total no of operations per time scale, type of messages, destination and origin).

**Scenario: Time range filtering**

**Given** a user is viewing the Business Events Overview Dashboard

**When** they select a specific time range

**Then** the data on the Business Events Overview Dashboard updates to reflect metrics from that selected period.

**Scenario: Performance and responsiveness**

**Given** the Business Events Overview Dashboard is accessed with a large dataset

**When** it renders

**Then** it should load quickly without significant delay.

**Scenario: Access control**

**Given** a user is not authorized

**When** they attempt to access the Business Events Overview Dashboard

**Then** access is denied and an appropriate message is displayed.

**Scenario: Read-only mode**

**Given** an authorized user is interacting with the Business Events Overview Dashboard

**When** they view the data

**Then** they are unable to modify or edit any part of the Business Events Overview Dashboard.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-23037 - A Participant uses pre-configured dashboards for monitoring business events](../README.md) (Epic)

