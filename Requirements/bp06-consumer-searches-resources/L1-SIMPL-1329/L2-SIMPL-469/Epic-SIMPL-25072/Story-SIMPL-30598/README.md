<!--
key: SIMPL-30598
type: Story
summary: "[API] Provider use quick search with quality filter (minimum score and classification)(xfsc-adv-search)"
status: DevTeam PBI is ready for Implementation check
priority: High
to_integrate: "Yes"
parents: [SIMPL-25072]
created: 2026-07-22
updated: 2026-12-01
-->

# SIMPL-30598 - [API] Provider use quick search with quality filter (minimum score and classification)(xfsc-adv-search)

> **Trace:** [BP06 · SIMPL-10769](../../../../README.md) (L0) › [SIMPL-1329](../../../README.md) (L1) › [SIMPL-469](../../README.md) (L2) › [SIMPL-25072](../README.md) (Epic) › SIMPL-30598 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Consumer,

**I want to** filter resource descriptions by minimum quality score and minimum quality classification through the Quick Search UI,

**so that** I can efficiently discover resources that meet my quality requirements without manually inspecting each result.

##### Technical Details:

- Extend the catalogue client backend component (https://code.europa.eu/simpl/simpl-open/integration/resource-discovery/search-engine/catalogue-search/catalogue-client-be) to expose two optional search filters:
  - Minimum Quality Score
  - Minimum Quality Classification
- Allow users to enter/select the desired filter values as part of the Advanced Search criteria.
- When a search is executed, invoke the Catalogue Adapter search API passing the selected quality filter parameters.

##### Acceptance Criteria

**AC1 – Filter by Minimum Quality Score**

**Given** I am authenticated as a Consumer

**And** I have access rights to perform quick searches

**When** I specify a minimum quality score and execute the search

**Then** the catalogue client invokes the search API with the selected minimum score

**And** only resources satisfying the specified score threshold are displayed in the results.

---

**AC2 – Filter by Minimum Quality Classification**

**Given** I am authenticated as a Consumer

**And** I have access rights to perform quick searches

**When** I specify a minimum quality classification and execute the search

**Then** the catalogue client invokes the search API with the selected classification

**And** only resources satisfying the specified classification threshold are displayed in the results.

---

**AC3 – Combined Filters**

**Given** both minimum score and minimum classification filters are specified

**When** the search is executed

**Then** the catalogue client submits both filter values to the search API

**And** only resources matching both criteria are displayed.

---

**AC4 – Results Visualization**

**Given** search results are returned from the Catalogue Adapter

**When** a resource contains Quality Assessment information

**Then** the quality score and quality classification are displayed for that resource in the search results.

---

**AC5 – Invalid Score Validation**

**Given** I am entering search criteria

**When** I provide a negative value for the minimum quality score

**Then** the system displays a validation error

**And** the search request is not submitted to the backend API.

**OpenAPI Definition**: \[https://code.europa.eu/simpl/simpl-open/integration/resource-discovery/search-engine/catalogue-search/catalogue-client-be/-/tree/develop/openapi?ref_type=heads\]

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-25072 - A Consumer selects a the metadata quality score range for quick search via a UI or API](../README.md) (Epic)

