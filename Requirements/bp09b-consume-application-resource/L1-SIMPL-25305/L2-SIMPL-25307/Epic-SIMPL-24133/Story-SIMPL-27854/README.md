<!--
key: SIMPL-27854
type: Story
summary: Consumer monitors application deployment logs and status through SemaphoreUI
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
components: [Infrastructure Management]
release: [Minor Release Q3-2026]
parents: [SIMPL-24133]
created: 2026-05-19
updated: 2026-12-01
-->

# SIMPL-27854 - Consumer monitors application deployment logs and status through SemaphoreUI

> **Trace:** [BP09B · SIMPL-10773](../../../../README.md) (L0) › [SIMPL-25305](../../../README.md) (L1) › [SIMPL-25307](../../README.md) (L2) › [SIMPL-24133](../README.md) (Epic) › SIMPL-27854 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Consumer,

**I want** to view the deployment status and logs in SemaphoreUI for applications deployed through SemaphoreUI,

**so that** I can monitor deployment progress and troubleshoot issues if the installation fails.

###### **Acceptance Criteria – Positive Scenarios****AC1 – Application deployment Status and Log**

- **Given** an application deployment has been successfully triggered in SemaphoreUI
- **When** I navigate to SemaphoreUI Deployment Details View page
- **Then** SemaphoreUI display the execution status and Logs for the application deployment and display it dynamically

**AC2 – Successful Completion**

- **Given** the SemaphoreUI application deployment finishes executing successfully
- **When** I navigate to SemaphoreUI Deployment Details View page
- **Then** I can view a green  status banner for a successful deployment

###### **Acceptance Criteria – Negative Scenarios****AC3 – Unsuccessful Completion**

- **Given** the SemaphoreUI application deployment finishes executing unsuccessfully
- **When** I navigate to SemaphoreUI Deployment Details View page
- **Then** I can view a red status banner for a failed deployment

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24133 - A Consumer monitors the deployment process of an application](../README.md) (Epic)

