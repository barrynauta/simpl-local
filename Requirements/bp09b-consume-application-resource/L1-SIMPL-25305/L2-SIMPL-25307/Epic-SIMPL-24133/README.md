<!--
key: SIMPL-24133
type: Epic
summary: A Consumer monitors the deployment process of an application
status: Defined
priority: Low
epic_name: A Consumer monitors the deployment process of an application
requirement_type: [Functional]
parents: [SIMPL-25307]
children: [SIMPL-27854]
created: 2026-02-17
updated: 2026-12-01
-->

# SIMPL-24133 - A Consumer monitors the deployment process of an application

> **Trace:** [BP09B · SIMPL-10773](../../../README.md) (L0) › [SIMPL-25305](../../README.md) (L1) › [SIMPL-25307](../README.md) (L2) › SIMPL-24133 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Consumer monitors the deployment process of an application**

<!-- field: description -->
## Description

| | |
| --- | --- |
| **As a** | Consumer |
| **I want to** | see exactly what is happening during the deployment |
| **so that** | I am informed of the progress and can manage issues |

**AC1: A consumer visualise progress and log streaming**

| | |
| --- | --- |
| **Given** | a deployment task is currently running |
| **when** | I open the deployment details view |
| **then** | status updates and execution logs shall be presented |

**AC2: A Consumer visualise error logging**

| | |
| --- | --- |
| **Given** | the execution of the deployment task encounters a technical failure |
| **when** | the error is reported back |
| **then** | I shall have access to the error messages allowing me to manage issues |

**AC3: A Consumer visualise the post-deployment success confirmation**

| | |
| --- | --- |
| **Given** | the execution of the application's deployment has completed all the required steps |
| **when** | the deployment execution has exited with success |
| **then** | the status shall be updated to success |

**AC4: A Consumer visualise the post-deployment failure message**

| | |
| --- | --- |
| **Given** | the execution of the application's deployment has has failed during its execution |
| **when** | the deployment execution has exited with error |
| **then** | the status shall be updated to failed |

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-25307 - A Consumer monitors deployment progress and validates results](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-27854 - Consumer monitors application deployment logs and status through SemaphoreUI](Story-SIMPL-27854/README.md) (Story)

