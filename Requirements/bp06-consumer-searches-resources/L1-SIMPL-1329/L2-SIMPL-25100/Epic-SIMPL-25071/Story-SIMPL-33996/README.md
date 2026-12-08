<!--
key: SIMPL-33996
type: Story
summary: "[API Implementation] Federated Catalogues Retrieve API (query-mapper)"
status: DevTeam PBI is ready for Implementation check
priority: High
to_integrate: "No"
parents: [SIMPL-25071]
created: 2026-09-28
updated: 2026-12-01
-->

# SIMPL-33996 - [API Implementation] Federated Catalogues Retrieve API (query-mapper)

> **Trace:** [BP06 · SIMPL-10769](../../../../README.md) (L0) › [SIMPL-1329](../../../README.md) (L1) › [SIMPL-25100](../../README.md) (L2) › [SIMPL-25071](../README.md) (Epic) › SIMPL-33996 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **No**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

##### User Story

**As a** participant

**I want** to retrieve the list of federated Governance Authorities available for federated search operations (through xfsc-adv-search component)

**so that** I can provide Consumers with the list of federated catalogues that can be selected as search targets in the Catalogue UI.

##### Description

This User Story implements the API defined for federated catalogue discovery.

The functionality enables the **xfsc-adv-search** component to retrieve the list of federated Governance Authorities and the corresponding catalogue information required to perform federated searches.

The API will be consumed by **xfsc-adv-search** and the returned information will be exposed to the Catalogue UI, allowing Providers and Consumers to select one or more federated catalogues before executing a Quick Search or an Advanced Search.

The response shall include the information required to identify and display each available federated catalogue within the Catalogue UI.

#### Technical Description

The implementation shall expose a new API on the **query-mapper-adapter** component.

When invoked, the API shall integrate with the **Identity Provider** component and invoke the **GET `/trustorAuthorities`** endpoint in order to retrieve the list of federated Governance Authorities trusted by the local Governance Authority.

The information returned by the Identity Provider shall be transformed and returned according to the API contract exposed by the query-mapper-adapter.

The API will be consumed by the **xfsc-adv-search** component, which will expose the returned catalogue information to the Catalogue UI, enabling Consumers to select the federated catalogues to be used as targets for Quick Search and Advanced Search operations.

Following IAA OpenAPI

\[https://code.europa.eu/simpl/simpl-open/security/access-control-and-trust/identity-provider-federation/identity-provider/identity-provider-be/-/blob/v3.0.3/openapi/identityprovider-tier1-v2.yaml?ref_type=tags\]

##### Acceptance Criteria

##### AC1 – Positive Scenario

**Given** I am authorized to invoke the Federated Catalogues Retrieval API

**When** I invoke the API

**Then** the API retrieves the list of Trustor Governance Authorities available for federated search operations

**And** the federated catalogue information is returned in the response

**And** each returned catalogue contains the information required to identify it (e.g. catalogue identifier, catalogue name, authority information)

**And** the API returns **HTTP 200 OK**.

##### AC2 – Empty Result Scenario

**Given** I am authorized to invoke the Federated Catalogues Retrieval API

**When** I invoke the API and no federated catalogues are available

**Then** the API returns an empty list of federated catalogues

**And** the API returns **HTTP 200 OK**.

##### AC3 – Identity Provider Error Scenario

**Given** I am authorized to invoke the Federated Catalogues Retrieval API

**When** the federated catalogues information cannot be retrieved due to an internal error

**Then** the request fails

**And** the API returns the corresponding error response according to the defined API contract

**And** the API returns the appropriate **HTTP 5xx** status code.

##### AC4 – Unauthorized Scenario

**Given** I am not authorized to invoke the Federated Catalogues Retrieval API

**When** I invoke the API

**Then** the request is rejected

**And** the API returns **HTTP 403 Forbidden**

**And** an authorization error response is returned.

##### AC5 – Authentication Required Scenario

**Given** I am not authenticated

**When** I invoke the Federated Catalogues Retrieval API

**Then** the request is rejected

**And** the API returns **HTTP 401 Unauthorized**

**And** an authentication error response is returned.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-25071 - A Consumer selects federated catalogues for quick search via UI and API](../README.md) (Epic)

