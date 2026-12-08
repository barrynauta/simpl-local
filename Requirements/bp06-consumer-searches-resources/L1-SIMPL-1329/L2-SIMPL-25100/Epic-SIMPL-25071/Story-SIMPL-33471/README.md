<!--
key: SIMPL-33471
type: Story
summary: "[API Implementation] Federated Catalogues Retrieve API (xfsc-adv-search)"
status: DevTeam PBI is ready for Implementation check
priority: High
to_integrate: "Yes"
parents: [SIMPL-25071]
created: 2026-09-16
updated: 2026-12-01
-->

# SIMPL-33471 - [API Implementation] Federated Catalogues Retrieve API (xfsc-adv-search)

> **Trace:** [BP06 · SIMPL-10769](../../../../README.md) (L0) › [SIMPL-1329](../../../README.md) (L1) › [SIMPL-25100](../../README.md) (L2) › [SIMPL-25071](../README.md) (Epic) › SIMPL-33471 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

##### User Story

**As a** Provider or Consumer

**I want** to retrieve the list of all catalogues from any Trustor Governance Authority

**so that** I can select the target catalogue when performing a Quick Search or an Advanced Search.

##### Description

This User Story implements the API defined for federated catalogue retrieval. The functionality enables Providers and Consumers to obtain the the list of all catalogues from any Trustor Governance Authority available for search operations.

The API will be consumed by the UI to populate the catalogue selection component displayed before executing a **Quick Search** or an **Advanced Search**. The response shall include the information required to identify and present each federated catalogue to the user.

The implementation must ensure that only valid and available federated catalogues are returned and that the response can be consumed consistently by both search workflows.

List of federated dataspace will be retrieved by invoking the API described in ticket SIMPL-33996

##### Acceptance Criteria

###### AC1 – Positive Scenario

**Given** I am authenticated as a Provider or Consumer

**And** I have a role authorising search operations

**When** I invoke the Federated Catalogues Retrieval API

**Then** the API returns the list of all catalogues from any Trustor Governance Authority

**And** each catalogue contains the information required to be available on UI app (Catalogue Name, CatalogueID, authorityURL)

**And** the response is returned successfully with HTTP 200 OK

##### AC2 – Empty Result Scenario

**Given** I am authenticated as a Provider or Consumer

**And** I have a role authorising search operations

**When** I invoke the Federated Catalogues Retrieval API and no federated catalogues are available

**Then** the API returns an empty list of federated catalogues

**And** the response is returned successfully with HTTP 200 OK

##### AC3 – Technical Error Scenario

**Given** I am authenticated as a Provider or Consumer

**And** I have a role authorising search operations

**When** I invoke the Federated Catalogues Retrieval API and an error occurs while retrieving the federated catalogues

**Then** the API returns HTTP 5xx according to the error condition.

##### AC4 – Unauthorized Role Scenario

**Given** I am authenticated as a Provider or Consumer

**And** I do not have a role authorising search operations

**When** I invoke the Federated Catalogues Retrieval API

**Then** the request is rejected due to insufficient permissions (403 error)

**And** the API returns an authorization error response

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-25071 - A Consumer selects federated catalogues for quick search via UI and API](../README.md) (Epic)

