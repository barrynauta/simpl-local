<!--
key: SIMPL-26127
type: Story
summary: API Modification Workflow Discovery with Resource Type Filtering
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
parents: [SIMPL-24265]
created: 2026-04-09
updated: 2026-12-01
-->

# SIMPL-26127 - API Modification Workflow Discovery with Resource Type Filtering

> **Trace:** [SA08 · SIMPL-25627](../../../../README.md) (L0) › [SIMPL-25631](../../../README.md) (L1) › [SIMPL-25640](../../README.md) (L2) › [SIMPL-24265](../README.md) (Epic) › SIMPL-26127 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Provider

**I want** to retrieve only the workflows that can be linked to a specific Resource Description type (Application or Data)

**So that** I can associate the correct workflow with a Resource Description

**Functional Description**

The existing APIs for workflow discovery are extended to support filtering workflows by resource type.

This enables SD Tooling and users to retrieve only workflows compatible to be linked with a specific Resource Description (RD) type. The API continues to act as the integration layer between SD Tooling and the Asset Orchestrator, enhancing usability without breaking existing behavior.

**Scenario: Workflow Retrieval by Resource Type**

The user wants to retrieve available workflows that can be linked to a specific Resource Description type (Application or Data).

**Positive Scenario – Filter Workflows by Resource Type**

**Given** I am an authenticated user

**And** I want to retrieve the list of available workflows

**And** I specify a resource type filter

**When** I call the workflow retrieval API with tag = RD_APP or RD_DATA

**Then** The API returns only workflows tagged with resource_type = RD_APP or RD_DATA

**And** the API responds with status code 200

**Default Scenario – No Filter Provided**

**Given** I am an authenticated user

**And** I want to retrieve the list of available workflows

**And** I do not provide any resource type filter

**When** I call the workflow retrieval API without the tag parameter

**Then** The API returns all available workflows regardless of resource type

**And** the API responds with status code 200

**Notes**

- The tag parameter is optional.
- Supported values are:
  - RD_APP → Application workflows
  - RD_DATA → Data workflows
- Authentication and authorization are handled by existing mechanisms and are out of scope for this feature.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24265 - A Provider links and configures a workflow for an application resource](../README.md) (Epic)

