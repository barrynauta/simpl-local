<!--
key: SIMPL-21647
type: Story
summary: "[API] A provider consults the version history of a resource description via API (SD tooling)"
status: Ready for DG Acceptance
priority: High
to_integrate: "Yes"
parents: [SIMPL-13658]
created: 2025-12-02
updated: 2026-12-06
-->

# SIMPL-21647 - [API] A provider consults the version history of a resource description via API (SD tooling)

> **Trace:** [BP05B · SIMPL-10768](../../../../README.md) (L0) › [SIMPL-12897](../../../README.md) (L1) › [SIMPL-12904](../../README.md) (L2) › [SIMPL-13658](../README.md) (Epic) › SIMPL-21647 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

### Storycard

| | |
| --- | --- |
| As a | Provider |
| I want | to retrieve the version history of one of my own resource descriptions via API |
| so that | I can review it and decide if any action should be taken. |

### Technical Details

From a technical perspective, the **sd-tooling-be** component will invoke the following API exposed by the **query-mapper-adapter**:

`/participants/resourceDescriptions/{resourceDescriptionId}/version`,

which is defined in the following OpenAPI specification file:

\[https://code.europa.eu/simpl/simpl-open/development/gaia-x-edc/poc-gaia-edc/-/blob/main/openapi/adapter_openapi.yaml?ref_type=heads\]

### Acceptance criteria

| Scenario | A Provider consults the version history of one of its own resource descriptions via API - positive case |
| --- | --- |
| Given | I am authenticated as Provider |
| and | I have a role authorising the management of resource descriptions |
| when | I request to retrieve the version history of one of my own resource descriptions  |
| then |  the version history of this resource description is returned. |
|   |   |
| Scenario | A Provider consults the version history of one of its own resource descriptions via API - negative case: not own resource description |
| Given | I am authenticated as Provider |
| and | I have a role authorising the management of resource descriptions |
| when | I request to retrieve the version history of a resource description not published by me  |
| then | an error message is returned. |
|   |   |
| Scenario | A Provider consults the version history of one of its own resource descriptions via API - negative case: resource description not existing |
| Given | I am authenticated as Provider |
| and | I have a role authorising the management of resource descriptions |
| when | I request to retrieve the version history of a resource description that does not exist  |
| then | an error message is returned. |
|   |   |
| Scenario | A Provider consults the version history of one of its own resource descriptions via API - negative case: bad request |
| Given | I am authenticated as Provider |
| and | I have a role authorising the management of resource descriptions |
| when | I request to retrieve the version history of one of my own resource descriptions  |
| and | I send a malformed request |
| then | an error message is returned. |
|   |   |
| Scenario | A Provider consults the version history of one of its own resource descriptions via API - negative case: internal server error |
| Given | I am authenticated as Provider |
| and | I have a role authorising the management of resource descriptions |
| when | I request to retrieve the version history of one of my own resource descriptions  |
| and | there is an internal server error |
| then | an error message is returned. |

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-13658 - A Provider consults the version history of one of its own resource descriptions](../README.md) (Epic)

