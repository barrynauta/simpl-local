<!--
key: SIMPL-28428
type: Story
summary: "[API] Consumer use quick search with quality filter (minimum score and classification)"
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "No"
parents: [SIMPL-25072]
created: 2026-06-02
updated: 2026-12-01
-->

# SIMPL-28428 - [API] Consumer use quick search with quality filter (minimum score and classification)

> **Trace:** [BP06 · SIMPL-10769](../../../../README.md) (L0) › [SIMPL-1329](../../../README.md) (L1) › [SIMPL-469](../../README.md) (L2) › [SIMPL-25072](../README.md) (Epic) › SIMPL-28428 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **No**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Consumer,

**I want to** filter resource descriptions by overall quality score and overall quality classification for Quick Search,

**so that** I can efficiently find resource descriptions based on their quality assessment outcomes.

##### Technical Details:

- Add two optional filter fields to the Quick Search: **minimum score** and **minimum classification**.
- Filtering by overall score and/or classification is applied alongside existing search criteria and contributes to the final result set.
- If there is no **minimum score** or **minimum classification** set, than the respective filter is ignored and all results are returned
- The quick search shall return the score and the classification for every result

##### Acceptance Criteria

###### AC1

**Given** I am authenticated as a Consumer

**And** I have access rights to search resource descriptions (CATALOGUE_SEARCHER)

**When** I apply the optional minimum score filter in Quick Search

**Then** only resource descriptions with a score larger or equal to the minimum are returned.

###### AC2

**Given** I am authenticated as a Consumer

**And** I have access rights to search resource descriptions (CATALOGUE_SEARCHER)

**When** I apply the optional minimum classification filter in Quick Search

**Then** only resource descriptions with the minimum classification or better are returned.

###### AC3

**Given** both minimum score and minimum classification filters are applied simultaneously

**When** search is executed

**Then** only resource descriptions matching both filter criteria are returned.

###### AC4

**Given** a search with one or more search terms and a quality filter (score or classification)

**And** a resource description matching the search terms

**And** that resource description does not include a Quality Assessment Record

**When** the search is performed

**Then** that resource description is excluded from the filtered result set

**And** the search completes successfully

###### AC5

**Given** a search with one or more search terms and no quality filter (neither a score nor a classification filter)

**When** the search is performed

**Then** all resource descriptions matching the search terms are returned in the search results

**And** the presence or absence of a Quality Assessment Record in a resource description does not impact its presence in the search result

**And** the value of the quality score of a resource description does not impact its presence in the search result

###### AC6

**Given** I am authenticated as a Consumer

**And** I have access rights to **search :** resource descriptions

**When** search is executed

**Then** the results contain the score and classification for every returned entry that has a QAR

###### AC7

**Given** I am authenticated as a Consumer

**And** I have access rights to search resource descriptions

**When** I apply the optional minimum score filter in Quick Search

**And** the minimum score is negative

**Then** the system should show an error message and not perform the search

**OpenAPI Definition**: https://code.europa.eu/simpl/simpl-open/development/gaia-x-edc/poc-gaia-edc/-/blob/develop/openapi/tier2-gateway/t2-adapter-openapi.yaml?ref_type=heads

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-25072 - A Consumer selects a the metadata quality score range for quick search via a UI or API](../README.md) (Epic)

