<!--
key: SIMPL-24652
type: Story
summary: "[UI] Retrieve Available Workflows and Render Workflow‑Enabled Template (Data Orchestration)"
status: DevTeam PBI is ready for Implementation check
priority: High
to_integrate: "Yes"
parents: [SIMPL-22371]
created: 2026-03-03
updated: 2026-12-01
-->

# SIMPL-24652 - [UI] Retrieve Available Workflows and Render Workflow‑Enabled Template (Data Orchestration)

> **Trace:** [SA01 · SIMPL-16074](../../../../README.md) (L0) › [SIMPL-19291](../../../README.md) (L1) › [SIMPL-19319](../../README.md) (L2) › [SIMPL-22371](../README.md) (Epic) › SIMPL-24652 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

### Storycard

| | |
| --- | --- |
| As a | Provider Participant (through Sd-Tooling Frontend) |
| I want | to visualize/use a dedicated template that enables workflow configuration when creating a resource description |
| so that | I can select and configure a data‑processing workflow associated with the resource asset, whenever the selected sharing method supports workflow‑based processing. |

### Technical details

- The association of a workflow to a data resource is implemented by reusing the existing template mechanism based on the resourceDataAddress. After selecting a resource sharing method, if workflow‑based processing is supported for that method, the system exposes a dedicated processing‑workflow template among the available templates.
- Templates are defined using jsonSchema and jsonSchemaUI, which determine the fields that the frontend must render. The frontend retrieves these schemas via the already available APIs (ResourceAddressManagement APIs) and uses them to build the workflow‑related UI dynamically. This includes both the workflow selector and the YAML configuration field.
- The workflow selector is populated by application frontend logic invoking the `GET /workflows` API exposed by the AssetOrchestrator through the Tier‑1 gateway (\[REDACTED\]).
- The workflows returned by this API include those defined by the provider in Orchestration Platform, as well as those implemented within Simpl and activated by provider through Orchestration Platform itself.
- Alongside the workflow selector, the template also includes a workflow‑configuration field, allowing the user to define the workflow parameters in YAML format. This enables complete configuration of the workflow that will be associated with the data resource asset.

Following ticket for processing workflow template creation -> \[REDACTED\]

**ACCEPTANCE CRITERIA**

##### **Processing‑workflow template is visible when applicable****Given** the user is creating a new resource description

**And** the selected sharing method supports processing workflows

**When** the system retrieves the list of available templates

**Then** the list of templates is shown

**And** the the user can see a dedicated template for configuring a processing workflow

##### **Workflow‑related fields are displayed****Given** the user has selected the processing‑workflow template

**When** the template loads

**Then** field for selecting a workflow is displayed

**And** field for providing the workflow configuration is also displayed

##### **Workflow list is shown when available****Given** the user has selected the processing‑workflow template

**When** the system obtains the available workflows

**Then** the user sees a list of workflows that can be selected

##### **Error while retrieving workflows****Given** the user has selected the processing‑workflow template

**When** an error occurs while obtaining the workflow list

**Then** the user sees an error message indicating that workflows cannot be loaded

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-22371 - A Participant associates an event-triggered data orchestration workflow to a resource description](../README.md) (Epic)

