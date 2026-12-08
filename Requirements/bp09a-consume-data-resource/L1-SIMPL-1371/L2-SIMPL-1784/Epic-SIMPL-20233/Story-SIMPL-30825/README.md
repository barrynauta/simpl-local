<!--
key: SIMPL-30825
type: Story
summary: "[API] Retrieve Kafka broker information for Data Streaming (edc-connector-adapter-be)"
status: DevTeam PBI is ready for Implementation check
priority: High
to_integrate: "Yes"
parents: [SIMPL-20233]
created: 2026-07-27
updated: 2026-12-01
-->

# SIMPL-30825 - [API] Retrieve Kafka broker information for Data Streaming (edc-connector-adapter-be)

> **Trace:** [BP09A · SIMPL-10772](../../../../README.md) (L0) › [SIMPL-1371](../../../README.md) (L1) › [SIMPL-1784](../../README.md) (L2) › [SIMPL-20233](../README.md) (Epic) › SIMPL-30825 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Contrac Consumption component (contract-consumption-be),

**I want** to retrieve Kafka connection details from the EDC Connector Adapter

**so that** I can provide the information required by consumers to access data-streaming assets

**Description**

Implement a new API in the **EDC Connector Adapter** component responsible for retrieving and exposing Kafka broker connection information associated with a data-streaming asset.

The API will be consumed by the **contract-consumption-be** component and will act as the integration point between the platform and the EDC ecosystem for retrieving Kafka-related connectivity metadata.

The API business logic will invoke following edc connector API.

GET {consumer_host}/management/v3/edrs/{transferId}/dataaddress X-\[REDACTED\]

##### Acceptance Criteria

###### AC1 - Kafka information retrieval

**Given** a valid request for a data-streaming asset

**When** the API is invoked

**Then** the EDC Connector Adapter shall retrieve the provider Kafka connection information (set within resource description definition) from the underlying EDC ecosystem.

###### AC2 - Error handling

**Given** Kafka connection information cannot be retrieved

**When** the request is processed

**Then** the API shall return following error responses:

- 400 (request is malformed)
- 404 (does not exist any connection information for the specific transfer process)

##### AC3 - Invalid or Not Found Transfer ID

**Given** a request containing an invalid or non-existing `transferId`

**When** the API invokes the EDC Connector data address endpoint

**Then** the API shall return a `404 Not Found` response (or the corresponding platform-standard error code) indicating that the transfer cannot be found.

##### AC4 - Authentication and Authorization Failure

**Given** the caller is not authenticated or is not authorized to access the requested Kafka connection information

**When** the API is invoked

**Then** the API shall return the appropriate authentication or authorization error response according to platform security standards (`401 Unauthorized` or `403 Forbidden`).

##### AC5 - EDC Connector Unavailable or Timeout

**Given** the EDC Connector does not respond within the configured timeout or is unavailable

**When** the API attempts to retrieve the Kafka connection information

**Then** the API shall return an appropriate integration error response according to platform standards.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-20233 - A Provider streams a data resource to a Consumer](../README.md) (Epic)

