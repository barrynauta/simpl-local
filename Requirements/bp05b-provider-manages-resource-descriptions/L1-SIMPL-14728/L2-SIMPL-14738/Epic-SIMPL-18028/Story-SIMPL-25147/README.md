<!--
key: SIMPL-25147
type: Story
summary: "[API] API for retrieving a resourceAddress info (EdcConnectorAdapter)"
status: Ready for DG Acceptance
priority: High
to_integrate: "Yes"
parents: [SIMPL-18028]
created: 2026-03-16
updated: 2026-12-01
-->

# SIMPL-25147 - [API] API for retrieving a resourceAddress info (EdcConnectorAdapter)

> **Trace:** [BP05B · SIMPL-10768](../../../../README.md) (L0) › [SIMPL-14728](../../../README.md) (L1) › [SIMPL-14738](../../README.md) (L2) › [SIMPL-18028](../README.md) (Epic) › SIMPL-25147 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

### Storycard

| | |
| --- | --- |
| As a | Participant Provider |
| I want | to retrieve (via sd-tooling-be) the *resourceAddress* associated with a resourceDescription, as previously stored in the connector during the assetRegistration stage |
| so that | I can correctly display the resource description based on the specific schema with which it was created. |

### Technical details

This ticket aims to implement a new API directly in the **EdcConnectorAdapter**, which communicates with the underlying EDC Connector to retrieve the *resourceAddress* associated with a specific resourceDescription.

When a consumer (e.g., SD‑ToolingBE or another client) requests to visualize or update a resourceDescription, the EdcConnectorAdapter shall:

- retrieve the resourceAddress stored during the initial assetRegistration or during any subsequent update by querying the EDC Connector’s API,
- return this data in JSON format to the requester.

The newly implemented EdcConnectorAdapter API must therefore:

1. **Expose a REST endpoint** to external components (e.g., SD‑ToolingBE).
2. **Query the EDC Connector** to obtain the resourceAddress for the requested resourceDescription.
3. **Return the retrieved structure as raw JSON**, preserving its format for correct downstream rendering and editing.\
    Following list of response code:

| HTTP Code | Description (context-specific) |
| --- | --- |
| **200 OK** | resourceAddress successfully retrieved |
| **400 Bad Request** | Invalid resource identifier |
| **404 Not Found** | Requested resourceAddress not found for the given resourceDescription |
| **406 Not Acceptable** | Unsupported response media type |
| **415 Unsupported Media Type** | Unsupported request media type |
| **502 Bad Gateway** | Underlying EDC Connector unreachable, failed request upstream |
| **500 Internal Server Error** | Unexpected adapter internal error |

##### Acceptance Criteria

##### Successful retrieval of resourceAddress

**Given** a valid `resourceDescription` identifier (`assetID`) is provided in a request to the API

**When** the API processes the request to retrieve the resource address associated with that identifier

**Then** the API returns the corresponding `resourceAddress` in JSON format

##### resourceAddress not available

**Given** a request is sent to the API to retrieve the resource address for a valid `resourceDescription` identifier (`assetID`)

**When** the API is unable to obtain the corresponding `resourceAddress` due to it being unavailable, missing, or due to an error occurring during retrieval

**Then** the API returns a response indicating that the requested `resourceAddress` is not available

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-18028 - A Provider updates common metadata of a new version of a Resource description via UI](../README.md) (Epic)

