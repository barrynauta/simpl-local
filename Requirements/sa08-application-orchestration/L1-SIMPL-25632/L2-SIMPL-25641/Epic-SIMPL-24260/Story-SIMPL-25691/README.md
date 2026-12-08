<!--
key: SIMPL-25691
type: Story
summary: Application Provider sends deployment instructions to Application Consumers via SemaphoreUI
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
parents: [SIMPL-24260]
created: 2026-04-01
updated: 2026-12-01
-->

# SIMPL-25691 - Application Provider sends deployment instructions to Application Consumers via SemaphoreUI

> **Trace:** [SA08 · SIMPL-25627](../../../../README.md) (L0) › [SIMPL-25632](../../../README.md) (L1) › [SIMPL-25641](../../README.md) (L2) › [SIMPL-24260](../README.md) (Epic) › SIMPL-25691 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As an** Application Provider,

**I want to** deliver deployment instructions to the target execution environment of an Application Consumer who has requested the application,

**so that** the Consumer can deploy the application in the target environment with minimal manual configuration.

**Acceptance Criteria**

**AC1 Deployment preparation completed successfully**

**Given** an Application Consumer has requested the consumption of an application

**and**  the requested application has an associated application resource description linked to a workflow for delivering deployment instructions

**and** the Consumer has provided all required Consumer‑specific inputs

**When** the workflow is triggered

**Then** it executes successfully without manual intervention

**and** the deployment instructions are made available in the Consumer's environment identified in the input

**AC2 Deployment preparation error handling**

**Given** the deployment‑preparation process is running

**When** an error occurs during the preparation of the Consumer’s target execution environment

**Then** the process stops and is marked as failed

**and** a clear error message is returned

**Technical Overview**

- The deployment‑preparation process is executed automatically through a predefined workflow provided by Simpl‑Open.
- The Consumer target environment (SemaphoreUI) is configured via APIs to:
  - register or update the application repository
  - configure variables, secrets, and a standard inventory
  - register the required deployment playbooks Consumer‑specific Inputs
- As part of Application Consumption the Consumer will finalise the SemaphoreUI configuration to fix the requirements

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24260 - A Provider executes the linked workflow on application consumption](../README.md) (Epic)

