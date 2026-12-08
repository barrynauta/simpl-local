<!--
key: SIMPL-26185
type: Story
summary: "[BE] Integrate SD‑Tooling‑BE With AssetOrchestrator for App Orchestration Scenario"
status: DevTeam PBI is ready for Implementation check
priority: High
to_integrate: "Yes"
parents: [SIMPL-24265]
created: 2026-04-10
updated: 2026-12-01
-->

# SIMPL-26185 - [BE] Integrate SD‑Tooling‑BE With AssetOrchestrator for App Orchestration Scenario

> **Trace:** [SA08 · SIMPL-25627](../../../../README.md) (L0) › [SIMPL-25631](../../../README.md) (L1) › [SIMPL-25640](../../README.md) (L2) › [SIMPL-24265](../README.md) (Epic) › SIMPL-26185 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

### Storycard

| | |
| --- | --- |
| As a | Provider Participant |
| I want | to validate and associate application‑orchestration information (workflow and related configuration) to an App‑type asset |
| so that | the Asset Orchestrator can correctly retrieve and use this information during the consumption and sharing phase of an APP offering, according to the selected App Orchestration scenario. |

### Technical details

During the creation of a new **resourceDescription of type APP**, the provider can select a **Resource Sharing Method** corresponding to one of the supported **App Orchestration scenarios**:

- **App Deployer (consumer‑managed deployment) (workflow-based)**
- **Provider Hosted – Manual Access**
- **Provider Hosted – Automatic Access (workflow‑based)**

Each sharing method is associated with a specific **resourceAddress template** that may include **workflow‑related information** (depending on the scenario).

Some App Orchestration templates are **workflow‑enabled**, meaning they allow the provider to define:

- a workflow identifier,
- the workflow configuration required to execute the workflow.

When a workflow‑enabled template is selected, **SD‑Tooling‑UI** exposes the corresponding fields for workflow selection and configuration (covered by UI ticket).

**SD‑Tooling‑BE** is responsible for validating and persisting this information.

As part of the **`/selfDescriptions/enriched` API**, SD‑Tooling‑BE must invoke the **Asset Orchestrator API (`POST /workflows`) (\[https://code.europa.eu/simpl/simpl-open/development/orchestration-platform/asset-orchestrator/-/blob/main/openapi/openapi-asset-orchestrator-v1.yaml?ref_type=heads\])** to validate and persist the association between:

- the **App asset** created during resourceDescription submission,
- the **workflow identifier** (when applicable),
- the **workflow configuration** (when applicable)

The request sent to Asset Orchestrator must include:

- resource asset reference (generated during resourceDescription creation),
- codeLocation of Orchestration Platform
- repositoryName of Orchestration Platform
- workflow identifier (if defined by the selected template),
- workflow configuration (if required by the selected template),
- provider email\
   \
  Upon receiving the request via `POST /workflows`, the Asset Orchestrator:
- validates the workflow identifier (if present),
- validates the workflow configuration against the workflow definition,
- persists the association between the App asset and the orchestration metadata,
- returns a structured error if validation fails.

If validation fails, **SD‑Tooling‑BE** propagate the error to the frontend.

If validation succeeds, the App asset retains a valid orchestration reference that the Asset Orchestrator can later retrieve during **consumption/sharing time** to determine:

- whether a workflow must be triggered,
- which workflow to execute,
- which configuration to use,\

**ACCEPTANCE CRITERIA**

##### **AC – successful asset/workflow association****Given** a provider selects an App Orchestration sharing‑method template during the creation of an APP resourceDescription

**And** the template requires a workflow

**And** the provider supplies a valid workflow identifier

**And** the provider supplies a valid and complete workflow configuration

**When** the resourceDescription is submitted

**And** the asset is created

**Then** the system validates the workflow and its configuration via Asset Orchestrator

**And** the App asset–workflow association is recorded

**And** a success response is returned indicating that the orchestration metadata is active

##### **AC2 – Invalid workflow configuration****Given** a provider selects a workflow‑enabled App Orchestration template

**And** the provider supplies an invalid or incomplete workflow configuration

**When** the resourceDescription is submitted

**And** the asset is created

**Then** the system rejects the submission

**And** no App asset–workflow association is recorded

**And** a structured validation error is returned describing the configuration issue

 **AC – invalid workflow identifier**

**Given** a provider has selected a workflow‑enabled sharing‑method template during the creation of a resource description

**And** the provider provides a workflow identifier that does not exist or is not valid

**When** the resource description is submitted

**And** the asset is created

**Then** the system rejects the submission

**And** no workflow–asset association is recorded

**And** a structured error is returned indicating that the workflow identifier is invalid

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24265 - A Provider links and configures a workflow for an application resource](../README.md) (Epic)

