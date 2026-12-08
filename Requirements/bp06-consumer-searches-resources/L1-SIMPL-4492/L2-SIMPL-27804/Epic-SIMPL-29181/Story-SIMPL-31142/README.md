<!--
key: SIMPL-31142
type: Story
summary: "[UI] A Consumer consults the overview of resource descriptions returned from federated catalogues by a search request via UI"
status: PBI Defined
priority: Low
components: [Search]
parents: [SIMPL-29181]
created: 2026-08-04
updated: 2026-12-02
-->

# SIMPL-31142 - [UI] A Consumer consults the overview of resource descriptions returned from federated catalogues by a search request via UI

> **Trace:** [BP06 · SIMPL-10769](../../../../README.md) (L0) › [SIMPL-4492](../../../README.md) (L1) › [SIMPL-27804](../../README.md) (L2) › [SIMPL-29181](../README.md) (Epic) › SIMPL-31142 (Story)
>
> **Story** · ⚪ **Planned**

<!-- field: description -->
## Description

**As a** Consumer

**I want** to consult an overview of the search results from the federated data space catalogues via UI

**so that** I can decide on further actions.

##### Technical Design

1. Enhance the existing Search UI to display search results in a tab-based layout.
2. Upon clicking the **Search** button, a search request is sent to the **xfsc-adv-search** component (SIMPL-33462, SIMPL-33465).
3. The search results returned by **xfsc-adv-search** are grouped by federated catalogue.
4. The UI dynamically creates one tab for each federated catalogue selected in the search request.
5. Each tab displays only the resource descriptions returned by the corresponding federated catalogue.
6. Users can navigate across tabs to review and compare the results coming from the different federated catalogues.
7. For each resource description, the main properties are displayed according to the existing search results view.

######

**Quick Search**

- **Local Search** → invoke the local catalogue search API (catalogue-client-be GET /selfDescriptions) using the search term provided by the user.
- **Federated Search** → invoke the federated search API (SIMPL-33462) using the same search term and the selected federated catalogues.
- **Result Visualization** → create dedicated tabs for the local catalogue and each federated catalogue containing matching resource descriptions.

**Advanced Search**

- **Local Search** → invoke the local catalogue search API (catalogue-client-be POST /selfDescriptions) using the selected federated catalogues and the filters related to resource schema selected.
- **Federated Search** → invoke the federated search API (SIMPL-33465) using the selected federated catalogues and the filters related to federated search schema.
- **Result Visualization** → create dedicated tabs for the local catalogue and each federated catalogue containing matching resource descriptions.\

**Acceptance criteria**

##### Scenario 1 - Display search results grouped by catalogue

**Given** I am a Consumer that has submitted a search request via UI

**When** the search has been successfully processed

**And** the search results are returned to the UI

**Then** the search results are displayed in the UI

**And** the results are grouped into separate tabs according to the catalogues selected in the search request

**And** each tab clearly identifies the corresponding catalogue

**And** each tab displays only the resource descriptions returned for that catalogue

**And** for each resource description, the main properties defined by the existing search result view are displayed.

##### Scenario 2 - Paging results independently per catalogue

**Given** I am a Consumer viewing search results grouped into catalogue tabs

**And** the results of a catalogue contain multiple pages

**When** I navigate to another page within that catalogue tab

**Then** the UI displays the requested page for that catalogue

**And** the current page and search results displayed in the other catalogue tabs remain unaffected.

##### Scenario 3 - Catalogue returns no results

**Given** I am a Consumer that has submitted a search request including one or more catalogues

**When** the search is successfully processed for a catalogue

**And** no matching resource descriptions are returned for that catalogue

**Then** the UI displays the corresponding catalogue tab

**And** the tab indicates that no matching results were found

**And** the results available in the other catalogue tabs remain available and unaffected.

#####

##### Scenario 4 - Authentication or authorization failure

**Given** I am a Consumer that has submitted a search request including the local catalogue and/or one or more federated catalogues

**When** an authentication or authorization failure occurs while retrieving the results for the local catalogue or is returned for one of the federated catalogues

**Then** the UI displays the corresponding catalogue tab

**And** the UI indicates that the results could not be retrieved because of an authentication or authorization issue

**And** the error is distinguishable from a successful search returning no results

**And** the results available in the other catalogue tabs remain available and unaffected.

##### Scenario 5 - Catalogue unavailable or technical failure

**Given** I am a Consumer that has submitted a search request including the local catalogue and/or one or more federated catalogues

**When** the search cannot be completed for the local catalogue or one of the federated catalogues because the corresponding service is unavailable, the request times out, or another technical error occurs

**Then** the UI displays the corresponding catalogue tab

**And** the UI indicates that the results could not be retrieved because of a technical issue

**And** the error is distinguishable from a successful search returning no results

**And** the results available in the other catalogue tabs remain available and unaffected.

##### Scenario 6 - Metadata quality

**Given** I am a Consumer viewing search results from the local catalogue and one or more federated catalogues

**When** the search results are displayed in the UI

**Then** the metadata quality score is displayed for resource descriptions from the local catalogue, when available

**And** the metadata quality score is not displayed for resource descriptions coming from federated catalogues.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-29181 - A Consumer consults the overview of resource descriptions returned from federated catalogues by a search request via UI and API](../README.md) (Epic)

