<!--
key: SIMPL-35874
type: Story
summary: "[UI] Advanced Search: Use SEARCH Schema for Federated Catalogue Queries"
status: DevTeam PBI In Progress
priority: High
components: [Search]
parents: [SIMPL-25074]
created: 2026-10-26
updated: 2026-12-02
-->

# SIMPL-35874 - [UI] Advanced Search: Use SEARCH Schema for Federated Catalogue Queries

> **Trace:** [BP06 · SIMPL-10769](../../../../README.md) (L0) › [SIMPL-1329](../../../README.md) (L1) › [SIMPL-25100](../../README.md) (L2) › [SIMPL-25074](../README.md) (Epic) › SIMPL-35874 (Story)
>
> **Story** · 🟡 **In development**

<!-- field: description -->
## Description

**As a** Consumer

**I want to** see the appropriate search fields based on the catalogues selected for my search

**so that** I can perform searches using a schema that is compatible with the selected search scope (local or federated).

**Technical Details:**

The Advanced Search UI shall adapt the search form according to the selected catalogues.

If the Consumer selects only the local catalogue, the UI shall display the list of schemas available in the current data space. Once a schema is selected, the corresponding search fields shall be presented to the user.

If at least one federated catalogue is selected, the UI shall automatically use the schema of type **SEARCH** (see related ticket) as the reference schema and directly display its search fields, without requiring the user to select a schema.

To support this behavior, **catalogue-ui** shall invoke the schema retrieval API with the parameter `schemaType=SEARCH` whenever a federated search is requested.

**Acceptance criteria**

**AC1**

**Given** I am a Consumer performing an advanced search

**And** I only have selected my data space's catalogue

**When** I confirm my selection

**Then** the list of resource description schemas in my data space's catalogue is displayed

**And** I can select one of these schemas

##### AC2

**Given** I am a Consumer performing an advanced search

**When** I select at least one federated catalogue

**Then** the federated search schema is retrieved

**And** the fields of this schema are displayed as search fields

##### AC3

**Given** I am a Consumer performing an advanced search

**And** I have selected at least one federated catalogue

**When** the SEARCH schema is not available or cannot be retrieved

**Then** an error message is displayed informing me that the federated search fields are currently unavailable

**And** the federated Advanced Search form is not displayed

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-25074 - A Consumer selects federated catalogues for advanced search via UI and API](../README.md) (Epic)

