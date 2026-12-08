<!--
key: SIMPL-26057
type: Story
summary: "API Modification for Target application – Workflow Association"
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
parents: [SIMPL-24265]
created: 2026-04-07
updated: 2026-12-01
-->

# SIMPL-26057 - API Modification for Target application – Workflow Association

> **Trace:** [SA08 · SIMPL-25627](../../../../README.md) (L0) › [SIMPL-25631](../../../README.md) (L1) › [SIMPL-25640](../../README.md) (L2) › [SIMPL-24265](../README.md) (Epic) › SIMPL-26057 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As** an Application Provider

**I want to** associate an application workflow with a specific application RD,

**so that** the application consumption can be automated through a predefined workflow.

**Acceptance Criteria**

**Workflow Association**

**Scenario**

The Provider wants to associate an application resource with a previously defined application workflow and a configuration. The association is performed when the application resource description is submitted.

**Workflow associated with an Application RD**

**Given** I am an authenticated user with an application resource description management role

**And** I am creating an application resource description

**And** I have identified a previously defined application workflow

**And** I have provided a configuration valid for the associated configuration schema of the workflow

**When** I submit the application resource description

**Then** the API validates the workflow configuration and that the workflow has the RD_APP tag

**And** the API associates the application resource with the selected workflow and its configuration

**And** the resource title, workflow association, and configuration are stored in the Asset Orchestrator storage

**And** the API responds with status code **201**

**Negative Scenario – Invalid Workflow Configuration**

**Given** I am an authenticated user with an application resource description management role

**and** I am creating an application resource description

**and** I have identified a previously defined application workflow

**and** I have provided a configuration that is invalid according to the workflow configuration schema

**When** I submit the application resource description

**Then** the API rejects the request

**and** the application resource description is not created

**and** no workflow association is stored

**and** the API responds with status code 400 (Bad Request)

**Negative Scenario – Workflow without RD_APP tag**

**Given** I am an authenticated user with an application resource description management role

**and** I am creating an application resource description

**and** I have identified a previously defined workflow that hasn't the RD_APP tag

**and** I have provided a configuration

**When** I submit the application resource description

**Then** the API rejects the request

**and** the application resource description is not created

**and** no workflow association is stored

**and** the API responds with status code 400 (Bad Request)

**Notes**

Authentication and authorization error scenarios (unauthenticated or non‑authorised users) are considered out of scope for this feature and are handled by the global application resource description creation mechanism.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24265 - A Provider links and configures a workflow for an application resource](../README.md) (Epic)

