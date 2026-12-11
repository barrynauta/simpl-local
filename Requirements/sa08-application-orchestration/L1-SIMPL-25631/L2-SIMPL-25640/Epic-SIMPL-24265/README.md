<!--
key: SIMPL-24265
type: Epic
summary: A Provider links and configures a workflow for an application resource
status: Defined
priority: Low
epic_name: A Provider links and configures a workflow for an application resource
requirement_type: [Functional]
parents: [SIMPL-25640]
children: [SIMPL-26057, SIMPL-26127, SIMPL-26185, SIMPL-26939, SIMPL-27546]
created: 2026-02-19
updated: 2026-12-01
-->

# SIMPL-24265 - A Provider links and configures a workflow for an application resource

> **Trace:** [SA08 · SIMPL-25627](../../../README.md) (L0) › [SIMPL-25631](../../README.md) (L1) › [SIMPL-25640](../README.md) (L2) › SIMPL-24265 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider links and configures a workflow for an application resource**

<!-- field: description -->
## Description

As a **Provider**,

I want to link an existing workflow to an application resource and configure the resource‑specific parameters,

so that the workflow is automatically triggered during the application consumption phase.

**AC1. Provider links and configures an application workflow for an application resource**

**Given** I am authenticated as a Provider

**and** I am autorised to manage resource description

**and** an application resource description is available

**When** I link an application workflow to the resource description and configure the parameters of the workflow specific to that resource

**Then** the workflow is stored as linked to the resource

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-25640 - A Provider links and configures an application workflow for an application resource](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-26057 - API Modification for Target application – Workflow Association](Story-SIMPL-26057/README.md) (Story)
- 🔗 [SIMPL-26127 - API Modification Workflow Discovery with Resource Type Filtering](Story-SIMPL-26127/README.md) (Story)
- 🔗 [SIMPL-26185 - \[BE\] Integrate SD‑Tooling‑BE With AssetOrchestrator for App Orchestration Scenario](Story-SIMPL-26185/README.md) (Story)
- 🔗 [SIMPL-26939 - Delete workflow associations by assetId](Story-SIMPL-26939/README.md) (Story)
- 🔗 [SIMPL-27546 - \[UI\] Visualize destination address templates for app consumption (App Orchestration)](Story-SIMPL-27546/README.md) (Story)

