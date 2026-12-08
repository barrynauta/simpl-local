<!--
key: SIMPL-28699
type: Story
summary: "[API] - API to retrieve Metadata Quality Profile"
status: DevTeam PBI is ready for Implementation check
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-24109]
created: 2026-06-10
updated: 2026-12-01
-->

# SIMPL-28699 - [API] - API to retrieve Metadata Quality Profile

> **Trace:** [SA06 · SIMPL-22696](../../../../README.md) (L0) › [SIMPL-24082](../../../README.md) (L1) › [SIMPL-24092](../../README.md) (L2) › [SIMPL-24109](../README.md) (Epic) › SIMPL-28699 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

### Storycard

| | |
| --- | --- |
| As a | Participant |
| I want | to retrieve the Metadata Quality Profile information associated with each active offering schema |
| so that | I can understand the quality requirements and assess the completeness of the metadata |

### Technical Details

From a technical perspective, the **xfsc-adv-search** component will invoke a service exposed by the **Schema Management Service** to retrieve the Metadata Quality Profile information associated with the active schemas of the different offering types (data, infra, app).

The API to be invoked is schemas/{schemaName}/qualityProfiles/active.

Link of openAPI -> \[https://code.europa.eu/simpl/simpl-open/development/gaia-x-edc/simpl-schema-manager/-/blob/develop/openapi/tier2-gateway/t2-schema-openapi.yaml?ref_type=heads\]

### Acceptance criteria

##### **Acceptance criteria****Scenario A: Participant retrieves Metadata Quality Profile information – positive case**

**Given**

I am authenticated as Participant

**When**

I request to retrieve the Metadata Quality Profile information for the active offering schemas

**Then**

the information related to the Metadata Quality Profiles for each active offering schema is returned

**Scenario B: Participant retrieves Metadata Quality Profile information – error case (authenticated)**

**Given**

I am authenticated as Participant

**When**

I request to retrieve the Metadata Quality Profile information

and

the request cannot be properly fulfilled

**Then**

an appropriate error response is returned (e.g. 400, 403, 404, 406, 415, 500)

**Scenario C: Participant retrieves Metadata Quality Profile information – unauthenticated case**

**Given**

I am not authenticated

**When**

I request to retrieve the Metadata Quality Profile information

**Then**

the request is rejected with a 401 Unauthorized error

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24109 - A Participant consults the metadata quality rules via the UI and API](../README.md) (Epic)

