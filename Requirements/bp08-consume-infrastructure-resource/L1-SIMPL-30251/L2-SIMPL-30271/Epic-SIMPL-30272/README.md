<!--
key: SIMPL-30272
type: Epic
summary: A Consumer monitors deployment progress of the edge resource and validates results
status: Defined
priority: Low
epic_name: A Consumer monitors deployment progress of the edge resource and validates results
requirement_type: [Functional]
parents: [SIMPL-30271]
created: 2026-07-16
updated: 2026-12-01
-->

# SIMPL-30272 - A Consumer monitors deployment progress of the edge resource and validates results

> **Trace:** [BP08 · SIMPL-10771](../../../README.md) (L0) › [SIMPL-30251](../../README.md) (L1) › [SIMPL-30271](../README.md) (L2) › SIMPL-30272 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Consumer monitors deployment progress of the edge resource and validates results**

<!-- field: description -->
## Description

**As a** Consumer,

**I want to** see exactly what is happening during the deployment of the edge resource,

**So that** I am informed of the progress and can manage issues.

**AC1: A Consumer visualises real-time progress and log streaming**

**Given** a deployment task is currently running,

**When** I open the deployment details view,

**Then** status updates and execution logs shall be presented

**AC2: A Consumer visualises historical logs**

**Given** the execution of the deployment task encounters a technical failure,

**when** the error is reported back,

**then** I shall have access to the error messages allowing me to manage issues.

**AC3: A Consumer visualises the post-deployment success confirmation**

**Given** the edge deployment instructions of a cloud & edge bundle are provided to the Consumer

**And** the Consumer has initiated the execution of the edge resource deployment

**When** the execution of the edge resource deployment has sucessfully completed all the required steps

**Then** the status shall be updated to success

**AC4: A Consumer visualises the post-deployment failure message**

**Given** the edge deployment instructions of a cloud & edge bundle are provided to the Consumer

**And** the Consumer has initiated the execution of the edge resource deployment

**When** the execution of the edge resource deployment has has failed during its execution

**Then** the status shall be updated to failed

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-30271 - A Consumer monitors deployment progress and validates results](../README.md) (L2 Requirement)

