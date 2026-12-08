<!--
key: SIMPL-15584
type: Story
summary: "[API] API to provide a list of a provider's own resource descriptions (SD tooling)"
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
parents: [SIMPL-12899]
created: 2025-07-14
updated: 2026-12-01
-->

# SIMPL-15584 - [API] API to provide a list of a provider's own resource descriptions (SD tooling)

> **Trace:** [BP05B · SIMPL-10768](../../../../README.md) (L0) › [SIMPL-12897](../../../README.md) (L1) › [SIMPL-12898](../../README.md) (L2) › [SIMPL-12899](../README.md) (Epic) › SIMPL-15584 (Story)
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
| I want | to provide via an API a sorted (descendingly by publication date or alphabetically by Resource type) list of the resource descriptions summaries which I have published |
| so that | so that I can see a list of my Resource Descriptions and decide on any action to take on them |

### Acceptance criteria

**Positive case - default sorting**

| | |
| --- | --- |
| Given | I am authenticated as Provider |
| and | I have a role authorising the management of Resource Descriptions |
| and | there are resource descriptions published by me |
| when | I requests my own resource descriptions via API |
| then | the list of my previously published resource descriptions is returned, sorted by publication date in descending order (default). |

**Positive case - custom sorting**

| | |
| --- | --- |
| Given | I am authenticated as Provider |
| and | I have a role authorising the management of Resource Descriptions |
| and | there are resource descriptions published by me |
| when | I request my own resource descriptions via the API |
| and | include a valid `orderBy` query parameter |
| then | the list of my resource descriptions is returned, sorted according to the specified field. |

**No resources published**

| | |
| --- | --- |
| Given | I am authenticated as Provider |
| and | I have a role authorising the management of Resource Descriptions |
| and | there are no resource descriptions published by me |
| when | I request the my own resource descriptions via API |
| then | an empty list is returned. |

**Not authorised**

| | |
| --- | --- |
| Given | I am authenticated as Provider |
| and | I do not have a role authorising the management of Resource Descriptions |
| when | I requests my own resource descriptions via API |
| then | a message is returned that I am not authorised. |

**Not acceptable**

| | |
| --- | --- |
| Given | I am authenticated as Provider |
| and | I request my own resource descriptions via API |
| when | I specify a media type that is not supported |
| then | a 406 Not Acceptable error is returned. |

### Technical Information

The API will be exposed by the SD Tooling BE, for which the API definition is done in \[https://code.europa.eu/simpl/simpl-open/development/data1/sdtooling-api-be/-/blob/feature/SIMPL-14757/openapi/openapi-v2.yaml?ref_type=heads\] ). The API will be accessible externally via the Tier-1 Gateway, making it usable by third-party systems and the UI.

The data will be retrieved by the SD Tooling BE from the Query Mapper Adapter (at the GA side).

### Additional notes

SD Tooling BE API definition ticket: \[REDACTED\]

UI implementation ticket: \[REDACTED\]

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-12899 - A Provider consults an overview of its Resource descriptions via UI and API](../README.md) (Epic)

