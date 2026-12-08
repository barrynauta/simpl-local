<!--
key: SIMPL-15622
type: Story
summary: "[API] API to provide the full contents of a provider's own resource description to the UI"
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
parents: [SIMPL-12905]
created: 2025-07-14
updated: 2026-12-01
-->

# SIMPL-15622 - [API] API to provide the full contents of a provider's own resource description to the UI

> **Trace:** [BP05B · SIMPL-10768](../../../../README.md) (L0) › [SIMPL-12897](../../../README.md) (L1) › [SIMPL-12903](../../README.md) (L2) › [SIMPL-12905](../README.md) (Epic) › SIMPL-15622 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

### Storycard

| | |
| --- | --- |
| As a | provider |
| I want | to receive the details of one of my self-descriptions via an API |
| so that | I can inform myself about the details. |

### Acceptance criteria

| | |
| --- | --- |
| Given | there is a resource description published by myself |
| when | I request the details of an own resource description with its ID via API |
| then | all details of the resource description are returned. |

| | |
| --- | --- |
| Given | I authorised as a provider  |
| when | I requests a resource description with a syntactically valid ID |
| and | the ID refers to a not existing Resource description |
| then | an message is returned that the resource is not found. |

| | |
| --- | --- |
| Given | I am authorised as a provider  |
| when | I request a resource description not created by myself |
| then | an message is returned that I am not authorised. |

| | |
| --- | --- |
| Given | I am authorised as a provider |
| when | I requests a resource description with an incorrect UUID (e.g. too short or too many characters). |
| then | an message is returned that the request is bad. |

### Technical information

The endpoint is to be implemented in the SD Tooling backend.

The API will be accessible externally via the `Tier-1 Gateway`, making it available to the frontend or other provider applications.

The full contents of a provider's own resource description can be obtained by the SD tooling BE from the Query mapper adapter.

### Additional notes

- The analogous implementation ticket for the Query Mapper adapter is \[REDACTED\]
- The API definition ticket for the SD Tooling backend is \[REDACTED\]

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-12905 - A Provider consults the full contents of one of its own Resource descriptions via UI and API](../README.md) (Epic)

