<!--
key: SIMPL-19979
type: Story
summary: "[UI Integration] List Cloud Provisioner Templates"
status: DevTeam PBI is ready for Implementation check
priority: Medium
to_integrate: "Yes"
components: [Infrastructure Management]
release: [Minor Release Q3-2025]
parents: [SIMPL-2505]
created: 2025-10-24
updated: 2026-12-01
-->

# SIMPL-19979 - [UI Integration] List Cloud Provisioner Templates

> **Trace:** [SA04 · SIMPL-20583](../../../../README.md) (L0) › [SIMPL-20586](../../../README.md) (L1) › [SIMPL-20592](../../README.md) (L2) › [SIMPL-2505](../README.md) (Epic) › SIMPL-19979 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As an** Infrastructure Provider

**I want** a graphical interface to list all the Cloud Provisioner Templates

**So that** I can manage my templates efficiently and consistently

**Acceptance Criteria – Positive Scenarios**

**AC1 – Successful listing**

**Given** I am an authenticated Infrastructure Provider user

**And** I am on the "Infrastructure Provider UI App"

**When** I click the "Cloud Provisioner Templates" menu

**Then** the UI must send a request to the backend

**And** the backend process the request

**And** the UI receives a list of Cloud Provisioner Templates

**And** displays the list

**Acceptance Criteria – Negative Scenarios**

**AC2 – Unauthorised Access**

**Given** a request is sent without a valid authentication token

**When** the API receives the request

**Then** the system must return an authentication error message.

**AC3 – Internal Server Error**

**Given** I am an authenticated Infrastructure Provider user

**When** I display the list of Cloud Provisioner Templates

**And** an unexpected server-side error occurs

**Then** the system must display an error response

**Technical Details**

- UI Logic must map directly to \`GET /cloudProvisionerTemplates\` as defined in the OpenAPI spec
- Use optimistic UI updates only after receiving a success response
- Error handling to align with Problem type definitions in OpenAPI for the endpoint

—

**Dependencies**

- OpenAPI Spec: \[https://code.europa.eu/simpl/simpl-open/development/infrastructure/infrastructure-be/-/blob/develop/openapi/infrastructure-provisioning-api.yaml\]

Backend endpoint: GET /cloudProvisionerTemplates

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2505 - A Provider creates a new VM template by providing its building blocks](../README.md) (Epic)

