<!--
key: SIMPL-27845
type: Story
summary: Consumer triggers application deployment in a designated runtime environment via SemaphoreUI
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
components: [Infrastructure Management]
release: [Minor Release Q3-2026]
parents: [SIMPL-24071]
created: 2026-05-19
updated: 2026-12-01
-->

# SIMPL-27845 - Consumer triggers application deployment in a designated runtime environment via SemaphoreUI

> **Trace:** [BP09B · SIMPL-10773](../../../../README.md) (L0) › [SIMPL-25305](../../../README.md) (L1) › [SIMPL-25306](../../README.md) (L2) › [SIMPL-24071](../README.md) (Epic) › SIMPL-27845 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Consumer,

**I want** to use the SemaphoreUI previously deployed as a standalone instance on a VM+APP, to execute the deployment of an application into my desired environment,

**so that** I can use the application in my designated environment.

###### **Acceptance Criteria – Positive Scenarios****AC1 – Initiating Deployment via UI**

- **Given** I am an authenticated Consumer on **SemaphoreUI**
- **When** I select the Application to be deployed on my desired runtime environment
- **Then** SemaphoreUI will start the deployment process
- **And** SemaphoreUI updates the corresponding status.

**AC2 – Deployment Execution successful**

- **Given** SemaphoreUI successfully starts the installation task
- **When** the execution successfully  finishes within the runtime environment
- **Then** SemaphoreUI updates the corresponding status.

###### **Acceptance Criteria – Negative Scenarios****AC3 – Deployment Execution Failure**

- **Given** SemaphoreUI successfully starts the installation task
- **When** the execution fails within the runtime environment
- **Then** SemaphoreUI must stop the execution
- **And** SemaphoreUI updates the corresponding status.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24071 - A Consumer deploys the application](../README.md) (Epic)

