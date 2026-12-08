<!--
key: SIMPL-16118
type: Story
summary: "[API] A provider resource description manager retrieves a list of active schemas via API for the UI"
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
parents: [SIMPL-2285]
created: 2025-07-29
updated: 2026-12-01
-->

# SIMPL-16118 - [API] A provider resource description manager retrieves a list of active schemas via API for the UI

> **Trace:** [BP05B · SIMPL-10768](../../../../README.md) (L0) › [SIMPL-14688](../../../README.md) (L1) › [SIMPL-14730](../../README.md) (L2) › [SIMPL-2285](../README.md) (Epic) › SIMPL-16118 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

### Storycard

| | |
| --- | --- |
| As a | Provider  |
| I want | to be able to retrieve a list of resource types (list of active schemas) via the SD Tooling API from the Schema Storage |
| so that | I can select a schema for the creation of a new Resource Description. |

### Acceptance criteria

| Scenario | A Provider requests a list of resource types - positive case |
| --- | --- |
| Given | I am authenticated as a Provider |
| and | I have a role authorising the management of resource descriptions |
| When | I request a list of active resource types from the API |
| Then | a list resource types is returned |
|   |   |
| Scenario | A Provider requests a list of resource types - wrong role |
| Given | I am authenticated as a Provider |
| and | I do not have a role authorising the management of resource descriptions |
| When | I request a list of active resource types from the API |
| Then | a message is returned that I am not authorised. |
|   |   |
| Scenario | A Provider requests a list of resource types - internal server error |
| Given | I am authenticated as a Provider |
| and | I have a role authorising the management of resource descriptions |
| When | I request a list of active resource types from the API |
| and | there is an internal error |
| Then | a message is returned that an internal error occured, including a suitable error code. |

### Technical details

Extract the metadata for a resource description from the .ttl and return it to the FE from the API.

### Additional notes

- API definition ticket: \[REDACTED\]

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2285 - A Provider retrieves from the Governance Authority a list of published resource types](../README.md) (Epic)

