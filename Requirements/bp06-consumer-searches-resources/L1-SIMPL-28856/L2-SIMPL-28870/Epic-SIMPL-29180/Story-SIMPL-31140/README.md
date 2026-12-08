<!--
key: SIMPL-31140
type: Story
summary: A Governance Authority provides a consolidated search result to a Consumer
status: DevTeam PBI In Progress
priority: Medium
components: [Search]
parents: [SIMPL-29180]
created: 2026-08-04
updated: 2026-12-02
-->

# SIMPL-31140 - A Governance Authority provides a consolidated search result to a Consumer

> **Trace:** [BP06 · SIMPL-10769](../../../../README.md) (L0) › [SIMPL-28856](../../../README.md) (L1) › [SIMPL-28870](../../README.md) (L2) › [SIMPL-29180](../README.md) (Epic) › SIMPL-31140 (Story)
>
> **Story** · 🟡 **In development**

<!-- field: description -->
## Description

**As a** Governance Authority,

**I want to** provide the Consumer with resource descriptions collected from own and federated catalogues that match the submitted search request,

**so that** the Consumer can consult relevant resources across dataspaces.

**Acceptance criteria**

**Scenario 1 - one response, grouped per catalogue**

**Given** a Consumer that had submitted a search request

**When** I, the Governance Authority, have obtained the search results from each involved Trustor Governance Authority

**Then** Simpl-Open returns the results to the initiating Consumer in a single response

**And** the results remain grouped per catalogue, each group identifying its catalogue and the Governance Authority that provided it

**And** results from different catalogues are not merged into one combined list

**Scenario 2 - paging per catalogue**

**Given** a search result grouped per catalogue

**When** the Consumer requests a further page of results for one catalogue

**Then** Simpl-Open provides paging information for each catalogue group independently, as it does for a search on an own catalogue

**And** paging one group leaves the other groups unaffected

**Scenario 3 - a Trustor Governance Authority returns nothing**

**Given** a search request that includes one or more federated catalogues

**When** a Trustor Governance Authority cannot authenticate the request, or returns no results

**Then** Simpl-Open returns an empty group for that catalogue

**And** the groups of all other catalogues are returned unaffected

**Scenario 4 - Missing or Invalid Request**

**Given** I am a governance authority

**When** I got the Quick Search or Advanced Search API call with a missing, empty, or malformed catalogueIds parameter

**Then** the request is rejected

**And** the API returns HTTP 400 Bad Request

**Technical details:**

This US is covered with the implementation of SIMPL-34211 for advanced search and by SIMPL-34213 for quick search, and only for linkage to the epic.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-29180 - A Governance Authority provides a consolidated search result to a Consumer](../README.md) (Epic)

