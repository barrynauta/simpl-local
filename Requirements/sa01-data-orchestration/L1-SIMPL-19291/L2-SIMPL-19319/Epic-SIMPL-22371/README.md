<!--
key: SIMPL-22371
type: Epic
summary: A Participant associates an event-triggered data orchestration workflow to a resource description
status: Defined
priority: Low
epic_name: A Participant associates an event-triggered data orchestration workflow to a resource description
requirement_type: [Functional]
parents: [SIMPL-19319]
children: [SIMPL-20783, SIMPL-23617, SIMPL-24647, SIMPL-24652, SIMPL-26071, SIMPL-26909]
created: 2025-12-12
updated: 2026-12-01
-->

# SIMPL-22371 - A Participant associates an event-triggered data orchestration workflow to a resource description

> **Trace:** [SA01 · SIMPL-16074](../../../README.md) (L0) › [SIMPL-19291](../../README.md) (L1) › [SIMPL-19319](../README.md) (L2) › SIMPL-22371 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Participant associates an event-triggered data orchestration workflow to a resource description**

<!-- field: description -->
## Description

| | |
| --- | --- |
| **As a** | Participant |
| **I want** | to associate one of my workflows with a resource description during its creation,  |
| **so that** |  the workflow automatically starts when the defined resource description is consumed. |

**Acceptance Criteria**

**AC1. Association of workflow with resource description**

| | |
| --- | --- |
| **Given** | I am an authenticated user of a participant  |
| **and** | I have a role authorising the access to data orchestration workflows and the management of resource descriptions |
| **When** | I submit a resource description for a dataset that must trigger a workflow during consumption |
| **and** | I have assigned one of my previously created and stored workflows to the resource description |
| **and** | I have provided a configuration for the parameters required by the workflow |
| **Then** | Simpl-Open validates the provided configuration for the selected workflow |
| **and**  | registers the association between the resource description, the workflow, and its parameter configuration to be triggered on the consumption |

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19319 - Participant executes data orchestration workflows automatically based on events](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-20783 - API for Resource – Workflow Association and Configuration Validation](Story-SIMPL-20783/README.md) (Story)
- 🔗 [SIMPL-23617 - API for Workflow Execution and Execution Status](Story-SIMPL-23617/README.md) (Story)
- 🔗 [SIMPL-24647 - \[BE\] Integrate SD‑Tooling‑BE With AssetOrchestrator for Workflow Association](Story-SIMPL-24647/README.md) (Story)
- 🔗 [SIMPL-24652 - \[UI\] Retrieve Available Workflows and Render Workflow‑Enabled Template (Data Orchestration)](Story-SIMPL-24652/README.md) (Story)
- 🔗 [SIMPL-26071 - \[UI\] Retrieve workflow default from Asset Orchestrator (Data Orchestration)](Story-SIMPL-26071/README.md) (Story)
- 🔗 [SIMPL-26909 - \[UI\] Expose app sharing method templates with workflow configuration support (App Orchestration)](Story-SIMPL-26909/README.md) (Story)

