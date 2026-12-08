<!--
key: SIMPL-33465
type: Story
summary: "[API Implementation] extend API to request advanced search from query-mapper of GA (xfsc-adv-search)"
status: DevTeam PBI is ready for Implementation check
priority: High
to_integrate: "Yes"
parents: [SIMPL-25074]
created: 2026-09-16
updated: 2026-12-01
-->

# SIMPL-33465 - [API Implementation] extend API to request advanced search from query-mapper of GA (xfsc-adv-search)

> **Trace:** [BP06 · SIMPL-10769](../../../../README.md) (L0) › [SIMPL-1329](../../../README.md) (L1) › [SIMPL-25100](../../README.md) (L2) › [SIMPL-25074](../README.md) (Epic) › SIMPL-33465 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

##### User Story

**As a** Provider or Consumer

**I want** to perform an Advanced Search by specifying one or more federated catalogue identifiers

**so that** I can retrieve resource descriptions available in the selected federated catalogues.

##### Description

This User Story implements the API Simpl-33458 defined for catalogue-specific Advanced Search. The functionality enables Providers and Consumers to execute an Advanced Search against one or more federated catalogues by providing a collection of `catalogueIds`. The provided catalogue identifiers are used as the target federated catalogues while preserving the existing Advanced Search behaviour and filtering capabilities.

Regarding pagination, search results, and metadata quality information, the API will return the content provided by the response defined in SIMPL-31140

##### Flow:

*\[image: advancedSearch-34211.png\]*

##### Technical Detail

implements the API Simpl-33458

simply pass the parameters to query mapper component providing same API Simpl-34208 with implementation Simpl-34211

##### Acceptance Criteria

##### AC1 – Positive Scenario

**Given** I am authenticated as a Provider or Consumer

**And** I have a role authorising search operations

**And** I provide a valid `catalogueIds`

**When** I invoke the Advanced Search API

**Then** the search request is sent to the federation service with the selected catalogues and the search terms,

**And** the results it returns are delivered to me identified by catalogue,

**And** the API returns **HTTP 200 OK**.

##### AC2 – Invalid Request

**Given** I am authenticated as a Provider or Consumer

**When** I invoke the Advanced Search API with a missing, empty, or malformed `catalogueIds` parameter

**Then** the request is rejected before being forwarded to the downstream service

**And** the API returns **HTTP 400 Bad Request**

**And** an error response is returned indicating that the request payload is invalid.

##### AC3 – User Not Authorised

**Given** I am authenticated as a Provider or Consumer

**And** I do not have a role authorising search operations

**When** I invoke the Advanced Search API

**Then** the request is rejected

**And** the API returns **HTTP 403 Forbidden**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-25074 - A Consumer selects federated catalogues for advanced search via UI and API](../README.md) (Epic)

