<!--
key: SIMPL-16765
type: Story
summary: "[API] Fetch a list of Cloud Provisioner Templates – Backend"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
release: [Minor Release Q3-2025]
parents: [SIMPL-21044]
created: 2025-08-07
updated: 2026-12-01
-->

# SIMPL-16765 - [API] Fetch a list of Cloud Provisioner Templates – Backend

> **Trace:** [SA04 · SIMPL-20583](../../../../README.md) (L0) › [SIMPL-20584](../../../README.md) (L1) › [SIMPL-20589](../../README.md) (L2) › [SIMPL-21044](../README.md) (Epic) › SIMPL-16765 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As an** Infrastructure Provider

**I want** to retrieve the list of all Cloud Provisioner Templates via an API

**So that** I can view the available templates available for creation of new VM Templates.

—

**Acceptance Criteria – Positive Scenarios**

**AC1 – Retrieve All Cloud Provisioner Templates**

**Given** I am an authenticated Infrastructure Provider user with permission to view templates

**And** there are Cloud Provisioner Templates stored in the system

**When** I request the list of templates

**Then** the system must return all available Cloud Provisioner Templates,

**And** return 200 HTTP ok response

**AC2 – No Templates Available**

**Given** I am an authenticated Infrastructure Provider user with permission to view templates

**And** there are no templates stored in the system

**When** I request the list of templates

**Then** the system must return a success status

**And** return 200 HTTP ok response

**And** an empty array \`\[\]\` in the response body.

—

**Acceptance Criteria – Negative Scenarios**

**AC3 – Internal Server Error**

**Given** I am an authenticated Infrastructure Provider user

**When** an unexpected server-side error occurs while fetching the templates

**Then** the system must return a generic error message.

**And** return 500 HTTP response

—

**Technical Details**

- **Endpoint**: \`GET /cloudProvisionerTemplates\`
- **Response Schema**: As defined in the OpenAPI specification.
- **Error Handling**: All error responses must be as defined in the OpenAPI specification.

—

**Dependencies**

- **OpenAPI Spec**: \`\[https://code.europa.eu/simpl/simpl-open/development/infrastructure/infrastructure-be/-/blob/develop/openapi/infrastructure-provisioning-api.yaml\]\`

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-21044 - A Provider retrieves the details of an existing VM template](../README.md) (Epic)

