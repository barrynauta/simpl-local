<!--
key: SIMPL-30597
type: Story
summary: "[BE] [API Implementation] Retrieve Quality Assessment Record for Self-Description (xfsc-adv-search)"
status: DevTeam PBI is ready for Implementation check
priority: High
to_integrate: "Yes"
parents: [SIMPL-24112]
created: 2026-07-22
updated: 2026-12-01
-->

# SIMPL-30597 - [BE] [API Implementation] Retrieve Quality Assessment Record for Self-Description (xfsc-adv-search)

> **Trace:** [SA06 · SIMPL-22696](../../../../README.md) (L0) › [SIMPL-24083](../../../README.md) (L1) › [SIMPL-24095](../../README.md) (L2) › [SIMPL-24112](../README.md) (Epic) › SIMPL-30597 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Provider,

**I want to** retrieve the Quality Assessment Record (QAR) associated with one of my self-descriptions through a dedicated API endpoint,

**so that** I can access the complete quality assessment information and use it for visualization, analysis, and quality improvement purposes.

##### Technical Details

1. Implement the API operation **GET /self-descriptions/{selfDescriptionId}/quality-assessment-record** according to the approved OpenAPI specification.
2. Validate the provided `selfDescriptionId` and retrieve the corresponding Quality Assessment Record associated with the target self-description.
3. Enforce authentication and authorization checks to ensure that only authorized Providers can access the requested Quality Assessment Record.
4. Return the full QAR payload when available.
5. Return the response codes defined in the API contract:
    - **200 OK** when a Quality Assessment Record is available.
    - **204 No Content** when the self-description exists but no QAR is available.
    - **401 Unauthorized** when authentication is missing or invalid.
    - **403 Forbidden** when the caller is not authorized to access the requested self-description.
    - **404 Not Found** when the specified self-description does not exist.
6. Ensure that all error responses are compliant with **RFC 7807** and returned using the `application/problem+json` media type.

##### Acceptance Criteria

**AC1 – Successful retrieval of a Quality Assessment Record**

**Given** an authenticated and authorized Provider and an existing self-description with an associated Quality Assessment Record (QAR),

**When** the Provider invokes `GET /self-descriptions/{selfDescriptionId}/quality-assessment-record`,

**Then** the system returns **200 OK** and the complete QAR payload as defined in the API contract.

**AC2 – Retrieval of a non-existing self-description**

**Given** an authenticated Provider,

**When** the Provider invokes `GET /self-descriptions/{selfDescriptionId}/quality-assessment-record` using a `selfDescriptionId` that does not exist,

**Then** the system returns **404 Not Found** with an RFC 7807 compliant `application/problem+json` response.

**AC3 – Self-description exists but no QAR is available (204 No Content)**

**Given** an authenticated and authorized Provider and an existing self-description that has no associated Quality Assessment Record,

**When** the Provider invokes `GET /self-descriptions/{selfDescriptionId}/quality-assessment-record`,

**Then** the system returns **204 No Content** with an empty response body (no content is returned per HTTP semantics for 204).

**AC4 – Unauthenticated request (401 Unauthorized)**

**Given** a caller that provides no authentication token, or an expired or malformed token,

**When** the caller invokes `GET /self-descriptions/{selfDescriptionId}/quality-assessment-record`,

**Then** the system returns **401 Unauthorized** with an RFC 7807 compliant `application/problem+json` response, and no QAR data is disclosed.

**AC5 – Unauthorized Provider (403 Forbidden)**

**Given** an authenticated caller whose identity does not match the owner of the requested self-description,

**When** the caller invokes `GET /self-descriptions/{selfDescriptionId}/quality-assessment-record`,

**Then** the system returns **403 Forbidden** with an RFC 7807 compliant `application/problem+json` response, and no QAR data is disclosed.

##### OpenAPI Schema

https://code.europa.eu/simpl/simpl-open/development/gaia-x-edc/simpl-fc-service/-/blob/main/openapi/tier2-gateway/t2-fc-openapi.yaml?ref_type=heads (Definition task not yet implemented)

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24112 - A Provider consults detailed metadata quality scores for a specific resource description via the UI and API](../README.md) (Epic)

