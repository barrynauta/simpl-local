<!--
key: SIMPL-33462
type: Story
summary: "[API Implementation] extend API to request quick search from query-mapper of GA (xfsc-adv-search)"
status: DevTeam PBI is ready for Implementation check
priority: High
to_integrate: "Yes"
parents: [SIMPL-25071]
created: 2026-09-16
updated: 2026-12-01
-->

# SIMPL-33462 - [API Implementation] extend API to request quick search from query-mapper of GA (xfsc-adv-search)

> **Trace:** [BP06 · SIMPL-10769](../../../../README.md) (L0) › [SIMPL-1329](../../../README.md) (L1) › [SIMPL-25100](../../README.md) (L2) › [SIMPL-25071](../README.md) (Epic) › SIMPL-33462 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

##### User Story

**As a** Provider or Consumer

**I want** to perform a Quick Search on a specific federated catalogue

**so that** I can retrieve resource descriptions available in the selected federated catalogues.

##### Description

This User Story implements the API defined for catalogue-specific Quick Search. The functionality enables Providers and Consumers to execute a Quick Search against specific federated catalogues by providing the corresponding `catalogueIds`. The selected catalogues are used as the search target while preserving the existing Quick Search behaviour and filtering capabilities.

Regarding pagination, search results, and metadata quality information, the API will return the content provided by the response defined in SIMPL-31140

##### Flow

*\[image: quickSearch_34213.png\]*

##### Technical Detail

implements the API Simpl-33459

simply pass the parameters to query mapper component providing same API Simpl-34209 with implementation Simpl-34213

##### Acceptance Criteria

##### AC1 – Positive Scenario

**Given** I am authenticated as a Provider or Consumer

**And** I have a role authorising search operations

**And** I provide a valid `catalogueIds`

**When** I invoke the Quick Search API

**Then** the search request is sent to the federation service with the selected catalogues and the search terms,

**And** the results it returns are delivered to me identified by catalogue,

**And** the API returns **HTTP 200 OK**.

##### AC2 – Missing or Invalid Request

**Given** I am authenticated as a Provider or Consumer

**When** I invoke the Quick Search API with a missing, empty, or malformed `catalogueIds` parameter

**Then** the request is rejected before being forwarded to the query-mapper-adapter

**And** the API returns **HTTP 400 Bad Request**

**And** an error response is returned indicating that the request payload is invalid.

##### AC3 – User Not Authorised

**Given** I am authenticated as a Provider or Consumer

**And** I do not have a role authorising search operations

**When** I invoke the Quick Search API

**Then** the request is rejected

**And** the API returns **HTTP 403 Forbidden**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-25071 - A Consumer selects federated catalogues for quick search via UI and API](../README.md) (Epic)

