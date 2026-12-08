<!--
key: SIMPL-26054
type: Story
summary: Check Whether an Application Workflow Has Associated Resource Description
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
parents: [SIMPL-24258]
created: 2026-04-07
updated: 2026-12-01
-->

# SIMPL-26054 - Check Whether an Application Workflow Has Associated Resource Description

> **Trace:** [SA08 · SIMPL-25627](../../../../README.md) (L0) › [SIMPL-25630](../../../README.md) (L1) › [SIMPL-25639](../../README.md) (L2) › [SIMPL-24258](../README.md) (Epic) › SIMPL-26054 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Provider,

**I want to** retrieve, through an API, the list of workflow definitions linked to a resource description from my orchestration platform,

**So that** I can understand whether a workflow is still in use before deciding to remove it.

###### Acceptance Criteria

Scenario: **Retrieve workflow definitions linked to a resource**

The Provider needs visibility on whether a workflow is associated with one of its resource descriptions, to avoid deleting workflows that are still in use.

**Positive Case — Resource description provided**

**Given** I am an authenticated user,

**And** I am authorised to manage workflows,

**And** the resource description exists in my orchestration platform registry,

**When** I request the list of workflows associated with that resource description,

**Then** the API returns only the workflows linked to that resource description,

**And** each workflow includes its identifier and name,

**And** the API responds with status code **200**.

**Positive Case — No workflows linked to an existing resource description**

**Given** I am an authenticated user,

**And** I am authorised to manage workflows,

**And** the resource description exists in my orchestration platform registry,

**When** I request the workflows for that resource description,

**And** no workflows are linked to it in the orchestration platform,

**Then** the API returns an empty list,

**And** the API responds with status code **200**.

**Positive Case — No resource description provided**

**Given** I am an authenticated user,

**And** I am authorised to manage workflows,

**When** I request the list of workflows without providing any resource description,

**Then** the API returns all workflows that have at least one linked resource description from my orchestration platform registry,

**And** each workflow includes its identifier and name,

**And** the API responds with status code **200**.

**Negative Case — Resource description not found (404)**

**Given** I am an authenticated user,

**And** I am authorised to manage workflows,

**When** I request the workflows for a resource description that does not exist in my orchestration platform registry,

**Then** I am informed that the requested resource description was not found,

**And** the API responds with status code **404**.

**Negative Case — Unauthorised (401)**

**Given** I am not authenticated,

**When** I request the workflows for a resource description,

**Then** I am informed that authentication is required,

**And** the API responds with status code **401**.

**Negative Case — Forbidden (403)**

**Given** I am an authenticated user,

**And** I am not authorised to manage workflows,

**When** I request the workflows for a resource description,

**Then** I am informed that I am not authorised to access the requested resource,

**And** the API responds with status code **403**.

**Negative Case — Bad request (400)**

**Given** I am an authenticated user,

**And** I am authorised to manage workflows,

**When** I request the workflows using an invalid or malformed resource description identifier,

**Then** I am informed that the request parameters are not valid,

**And** the API responds with status code **400**.

#####

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24258 - A Provider deletes a workflow](../README.md) (Epic)

