<!--
key: SIMPL-19982
type: Story
summary: "[UI Integration] Add a Cloud Provisioning Template"
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
components: [Infrastructure Management]
release: [Minor Release Q3-2025]
parents: [SIMPL-2505]
created: 2025-10-24
updated: 2026-12-01
-->

# SIMPL-19982 - [UI Integration] Add a Cloud Provisioning Template

> **Trace:** [SA04 · SIMPL-20583](../../../../README.md) (L0) › [SIMPL-20586](../../../README.md) (L1) › [SIMPL-20592](../../README.md) (L2) › [SIMPL-2505](../README.md) (Epic) › SIMPL-19982 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As an** Infrastructure Provider

**I want** a graphical interface in SIMPL-Open to create (add) new Cloud Provisioner Templates

**So that** I can define reusable provisioning templates based on IaC, efficiently and consistently

**Acceptance Criteria – Positive Scenarios**

**AC1 – Successful Creation**

**Given** I am an authenticated Infrastructure Provider user

**And** I have completed the "Add Cloud Provisioner Template" form, filling-in all mandatory fields with data

**When** I click "Create"

**Then** the system must: validate the existence and format of input in mandatory fields locally

**And** send a request to \`/cloudProvisionerTemplates\`

**And** receive a Created response

**And** update the Cloud Provisioner Template List with the newly created one

**And** display a success notification

**Acceptance Criteria – Negative Scenarios**

**AC2 – Form Validation Failure**

**Given** I attempt to create a Cloud Provisioner Template

**When** mandatory fields are empty or contain invalid format

**Then** the UI must prevent submission and display validation errors in line with the relevant fields

**AC3 – Unauthorised Access**

**Given** a request is sent without a valid authentication token

**When** the API receives the request

**Then** the system must return an authentication error message.

**AC4 – Internal Server Error**

**Given** I am an authenticated Infrastructure Provider user

**When** I create a Cloud Provisioner Template

**And** an unexpected server-side error occurs

**Then** the system must display an error response

**AC5 – Backend Validation Error**

**Given** I am an authenticated Infrastructure Provider user

**And** I have completed the "Add Cloud Provisioner Template" form, filling-in all mandatory fields with data

**When** I click "Create"

**And** the UI has validated the existence and format of input in mandatory fields locally

**And** sent the request to \`/cloudProvisionerTemplates\`

**And** the backend/API rejects the request due to further backend validation processes

**Then** a meaningful error message regarding that specific validation error must be displayed in the UI

**—**

**Technical Details**

- Form must map directly to \`POST /cloudProvisionerTemplates \` and \`GET /cloudProvisionerTemplates\` payloads as defined in the OpenAPI spec
- Field validation rules (lengths, allowed values, numeric ranges) to follow both frontend and backend constraints
- Use optimistic UI updates only after receiving a success response
- Error handling to align with Problem type definitions in OpenAPI for each endpoint

**—**

**Dependencies**

- **OpenAPI Spec: \[https://code.europa.eu/simpl/simpl-open/development/infrastructure/infrastructure-be/-/blob/develop/openapi/infrastructure-provisioning-api.yaml\]**  \*\*
- **Backend endpoints: \`** POST /cloudProvisionerTemplates \` and \`GET /cloudProvisionerTemplates\`

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2505 - A Provider creates a new VM template by providing its building blocks](../README.md) (Epic)

