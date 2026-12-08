<!--
key: SIMPL-14637
type: Story
summary: System Administrator updates health check monitoring services
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
affected_release: [Minor Release Q3-2025]
parents: [SIMPL-20372]
created: 2025-06-25
updated: 2026-12-01
-->

# SIMPL-14637 - System Administrator updates health check monitoring services

> **Trace:** [BP12B · SIMPL-10777](../../../../README.md) (L0) › [SIMPL-2923](../../../README.md) (L1) › [SIMPL-2924](../../README.md) (L2) › [SIMPL-20372](../README.md) (Epic) › SIMPL-14637 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** System Administrator

**I want to** collect data on the health of Simpl-Open agents services as extension of the monitoring functionality

**so that** I take necessary actions in case of failing services

AC:

**Scenario: All Services Are Healthy (Positive Case)**

**Given** a set of Simpl-Open agents services for which the healthcheck is configured

**When** all these services are healthy

**Then** the healthcheck dashboard provides indicators that show all services are healthy

###### **Scenario: One or More Services Are Not Healthy (Negative Case)****Given** a set of Simpl-Open agents services for which the healthcheck is configured

**When** one or more services are not healthy

**Then** the healthcheck dashboard provides different indicators for the services that are not healthy and those that are healthy

NOTE: Input need from teams: IAA, Data1, Data2, Intra, C&C, Contract&Billing ,see the linked issues.

Q&A

- Should have some authentication between components? => No need, as we check if the service is up or down only;
- Why don't you define the AC error? What happen if health check status is down, which response is expected? => when service is down, it will be shown in the dashboard;
- Where define the URLs to each service to to collect the information? => the endpoints input from all teams are needed only.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-20372 - A Participant checks the health of the application components of their Simpl-Open agent](../README.md) (Epic)

