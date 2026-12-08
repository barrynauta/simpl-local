<!--
key: SIMPL-16169
type: Story
summary: "[API] Fetch List of VM Templates – Backend"
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
release: [Minor Release Q3-2025]
parents: [SIMPL-21043]
created: 2025-07-30
updated: 2026-12-01
-->

# SIMPL-16169 - [API] Fetch List of VM Templates – Backend

> **Trace:** [SA04 · SIMPL-20583](../../../../README.md) (L0) › [SIMPL-20584](../../../README.md) (L1) › [SIMPL-20588](../../README.md) (L2) › [SIMPL-21043](../README.md) (Epic) › SIMPL-16169 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As an** Infrastructure Provider

**I want** to retrieve the list of all VM Templates via the Infrastructure Management API

**So that** I can view existing templates for creation of consistent provisioning across environments

—

**Acceptance Criteria – Positive Scenarios**

**AC1 – Retrieve All Templates**

**Given** I am an authenticated Infrastructure Provider user with permission to view templates

**And** there are VM Templates stored in the system

**When** I request the list of templates

**Then** the system must return all available VM Templates

**And** the response must comply with the format defined in the OpenAPI specification

**AC2 – No Templates Available**

**Given** I am an authenticated Infrastructure Provider user with permission to view templates

**And** there are no templates stored in the system

**When** I request the list of templates

**Then** the system must return 200 OK

**And** an empty array \`\[\]\` in the response body

—

**Acceptance Criteria – Negative Scenarios**

**AC3 – Internal Server Error**

**Given** I am an authenticated Infrastructure Provider user with permission to view templates

**When** an unexpected server-side error occurs while processing the request

**Then** the system must return Internal Server Error

**And** an error message formatted according to the OpenAPI specification

—

**Technical Details**

Details and messages Based on OpenAPI

—

**Dependencies**

- OpenAPI Spec (full): \[https://code.europa.eu/simpl/simpl-open/development/infrastructure/infrastructure-be/-/blob/develop/openapi/infrastructure-provisioning-api.yaml\]
- DB Schema: \`templates\` table
- Related AC references:

—

**References**

- Confluence: \[R14 Provisioning Template\](\[REDACTED\])

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-21043 - A Provider retrieves all VM templates](../README.md) (Epic)

