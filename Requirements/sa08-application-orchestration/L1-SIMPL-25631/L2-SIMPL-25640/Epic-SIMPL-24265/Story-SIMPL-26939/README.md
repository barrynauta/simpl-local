<!--
key: SIMPL-26939
type: Story
summary: Delete workflow associations by assetId
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
parents: [SIMPL-24265]
created: 2026-04-27
updated: 2026-12-01
-->

# SIMPL-26939 - Delete workflow associations by assetId

> **Trace:** [SA08 · SIMPL-25627](../../../../README.md) (L0) › [SIMPL-25631](../../../README.md) (L1) › [SIMPL-25640](../../README.md) (L2) › [SIMPL-24265](../README.md) (Epic) › SIMPL-26939 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Participant

**I want to** delete all workflow associations linked to a catalog resource

**so that** I can remove automated workflow execution on consumption of that resource

**Acceptance Criteria**

**Positive Scenario – Remove existing workflow associations**

**Given** I am an authenticated user with permission to manage workflow definitions

**And** I have selected a catalog resource for deletion

**When** I request the deletion of all workflow associations for that resource

**Then** all workflow associations linked to the resource are removed

**And** the resource remains available in the catalog

**And** the API responds with status code **204 No Content**

**Positive Scenario - No associations currently present**

**Given** I am an authenticated user with permission to manage workflow definitions

**And** I have selected a catalog resource with no workflow associations

**When** I request the deletion of workflow associations for that resource

**Then** the request is processed successfully

**And** the API responds with status code **204 No Content**

**Negative Scenario - Resource not found**

**Given** I am an authenticated user with permission to manage workflow definitions

**And** the selected catalog resource does not exist or is not accessible

**When** I request the deletion of workflow associations

**Then** the request is rejected

**And** the API responds with status code **404 Not Found**

**Negative Scenario - Unauthorized**

**Given** I am not authenticated

**When** I request the deletion of workflow associations

**Then** the API responds with status code **401 Unauthorized**

\*\*

**Negative Scenario - Forbidden**

**Given** I am authenticated but do not have permission to manage workflow definitions

**When** I request the deletion of workflow associations

**Then** the API responds with status code **403 Forbidden**\*\*

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24265 - A Provider links and configures a workflow for an application resource](../README.md) (Epic)

