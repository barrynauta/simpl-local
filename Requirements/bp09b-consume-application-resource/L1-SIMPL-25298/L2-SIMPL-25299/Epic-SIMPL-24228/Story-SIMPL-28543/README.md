<!--
key: SIMPL-28543
type: Story
summary: Trigger Dagster workflow for application code access credentials delivery
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
parents: [SIMPL-24228]
created: 2026-06-04
updated: 2026-12-01
-->

# SIMPL-28543 - Trigger Dagster workflow for application code access credentials delivery

> **Trace:** [BP09B · SIMPL-10773](../../../../README.md) (L0) › [SIMPL-25298](../../../README.md) (L1) › [SIMPL-25299](../../README.md) (L2) › [SIMPL-24228](../README.md) (Epic) › SIMPL-28543 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As an** Application Provider,

**I want to** trigger an application workflow that generates and sends access credentials and connection details to an Application Consumer who has requested the application,

**so that** the Consumer can securely access and retrieve the application code as part of the consumption process.

**Acceptance Criteria**

**AC1 Credentials delivery completed successfully**

**Given** an Application Consumer has requested the consumption of an application

**and** the requested application has an associated application resource description linked to a workflow for credentials delivery

**and** the Consumer has provided valid contact details to receive access information

**When** the application workflow is triggered

**Then** it executes successfully without manual intervention

**and** the credentials and connection details required to access the application code are generated

**and** the generated credentials and connection details are sent to the Consumer using the provided contact details

**AC2 Credentials delivery error handling**

**Given** the credentials delivery workflow is running

**When** an error occurs during credential generation or notification delivery

**Then** the workflow stops and is marked as failed

**and** a clear error message is returned

**AC3 – Credentials delivery timeout handling**

**Given** the credentials delivery workflow is running

**When** the workflow execution exceeds the timeout threshold

**Then** the workflow is automatically stopped

**and** it is marked as failed

**and** a specific timeout error message is produced

**and** the failure is logged and visible to the Provider

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24228 - A Provider provides access to the application code](../README.md) (Epic)

