<!--
key: SIMPL-30824
type: Story
summary: "[API] Retrieve Kafka broker information for Data Streaming (contract-consumption-be)"
status: DevTeam PBI is ready for Implementation check
priority: High
to_integrate: "Yes"
parents: [SIMPL-20233]
created: 2026-07-27
updated: 2026-12-01
-->

# SIMPL-30824 - [API] Retrieve Kafka broker information for Data Streaming (contract-consumption-be)

> **Trace:** [BP09A · SIMPL-10772](../../../../README.md) (L0) › [SIMPL-1371](../../../README.md) (L1) › [SIMPL-1784](../../README.md) (L2) › [SIMPL-20233](../README.md) (Epic) › SIMPL-30824 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Consumer participant,

**I want** the platform to retrieve and expose the Kafka connection details associated with a data-streaming asset

**so that** I can configure a Kafka consumer and consume the published data stream.

##### Description

Implement a new API in the **contract-consumption-be** component that retrieves the Kafka connection information associated with a data-streaming asset.

The API shall invoke the **EDC Connector Adapter** component to obtain the Kafka connectivity details and expose them to the **catalogue-ui** component. The returned information will enable users to view the configuration required to connect as Kafka listeners and consume the streaming data.

##### Acceptance Criteria

###### AC1 - Successful retrieval of Kafka connection details

**Given** I am an authenticated Consumer participant

**And** I have access to a data-streaming asset through a valid contract

**When** I invoke the API to retrieve the Kafka connection details for the asset

**Then** the contract-consumption-be retrieves the Kafka connection details from the EDC Connector Adapter

**And** returns them to the caller.

###### AC2 - Response payload

**Given** the Kafka configuration is available

**When** the API returns successfully

**Then** the response shall include all Kafka connection information required by the Catalogue UI, including configured broker endpoint, topic information, security settings and authentication metadata as reported on SIMPL-30820.

###### AC4 - Error propagation

**Given** the EDC Connector Adapter returns an error or unavailable response

**When** the request is processed

**Then** the API shall return a meaningful error response according to platform standards.

##### AC5 - Unauthenticated user

**Given** the caller is not authenticated

**When** the API to retrieve Kafka connection details is invoked

**Then** the request shall be rejected

**And** the API shall return an authentication error according to platform standards (e.g. HTTP 401 Unauthorized)

**And** no Kafka connection information shall be returned.

##### AC6 - User without required permissions

**Given** I am an authenticated user

**And** I do not have access to the requested data-streaming asset or related contract

**When** I invoke the API to retrieve the Kafka connection details

**Then** the request shall be denied

**And** the API shall return an authorization error according to platform standards (e.g. HTTP 403 Forbidden)

**And** no Kafka connection information shall be returned.

##### AC7 - Unknown or invalid asset

**Given** I am an authenticated Consumer participant

**When** I invoke the API with an unknown, invalid, or non-existing asset identifier

**Then** the contract-consumption-be shall not retrieve any Kafka configuration

**And** the API shall return an error indicating that the asset cannot be found (e.g. HTTP 404 Not Found).

##### AC8 - Kafka configuration not available

**Given** I am an authenticated Consumer participant

**And** the requested asset exists and is accessible

**When** the EDC Connector Adapter does not provide Kafka connection details for the asset

**Then** the API shall return a meaningful error response according to platform standards

**And** the response shall clearly indicate that no Kafka configuration is available for the requested asset.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-20233 - A Provider streams a data resource to a Consumer](../README.md) (Epic)

