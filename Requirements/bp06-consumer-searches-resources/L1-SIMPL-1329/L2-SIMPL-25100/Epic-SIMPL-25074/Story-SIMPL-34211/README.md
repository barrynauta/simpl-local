<!--
key: SIMPL-34211
type: Story
summary: "[API Implementation] - extend API to request advanced search from query-mapper of GA (queryMapper Adapter)"
status: PBI INTERNAL QA
priority: High
parents: [SIMPL-25074]
created: 2026-10-01
updated: 2026-12-01
-->

# SIMPL-34211 - [API Implementation] - extend API to request advanced search from query-mapper of GA (queryMapper Adapter)

> **Trace:** [BP06 · SIMPL-10769](../../../../README.md) (L0) › [SIMPL-1329](../../../README.md) (L1) › [SIMPL-25100](../../README.md) (L2) › [SIMPL-25074](../README.md) (Epic) › SIMPL-34211 (Story)
>
> **Story** · 🟡 **In development**

<!-- field: description -->
## Description

##### User Story

**As a** Provider or Consumer

**I want** to perform an Advanced Search by specifying one or more federated catalogue identifiers

**so that** I can retrieve resource descriptions available in the selected federated catalogues.

##### Description

This User Story implements the API /federated/selfDescriptions/advanced (Simpl-34208)defined for catalogue-specific Advanced Search. The functionality enables Providers and Consumers to execute an Advanced Search against one or more federated catalogues by providing a collection of `catalogueIds`. The provided catalogue identifiers are used as the target federated catalogues while preserving the existing Advanced Search behaviour and filtering capabilities.

Regarding pagination, search results, and metadata quality information, the API will return the content provided by the response defined in SIMPL-31140

##### Flow:

*\[image: advancedSearch.png\]*

##### Technical Design

- implement API (Simpl-34208)
- extract identity attributes from consumer
- identify which catalogues are selected
- for catalogue of trustor authorities delegate request to trustor GA and pass extracted identity attributes so that trustor GA can map them (Simpl-31139)
- finally consolidate query by returning an array of resultsets where the array id reflects the catalogue-ID (Simpl-31140)
- handle error code from resultsets. If one query fails, only the resultset of this query is empty, but not the others. (Simpl-31140)

##### Acceptance Criteria

AC1 – Positive Scenario

Given I am authenticated as a Provider or Consumer

And I have a role authorising search operations

When I submit an advanced search query only referring to valid catalogueIds

Then the results returned are grouped by catalogue

And the API returns HTTP 200 OK.

##### AC2 – User Not Authorised

Given I am authenticated as a Provider or Consumer

And I do not have a role authorising search operations

When I submit an advanced search query

Then the request is rejected

And the API returns HTTP 403 Forbidden

##### AC3 – not authenticated user

Given I am a not authenticated user

When I submit an advanced search query including at least one invalid catalogueId

Then the request is rejected

And the API returns HTTP 502 failed mTLS handshake

##### AC4 – invalid catalogue ID

Given I am authenticated as a Provider or Consumer

And I do have a role authorising search operations

When I submit an advanced search query including at least one invalid catalogueId

Then the request is rejected

And the API returns HTTP 400 bad argument

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-25074 - A Consumer selects federated catalogues for advanced search via UI and API](../README.md) (Epic)

