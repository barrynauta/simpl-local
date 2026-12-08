<!--
key: SIMPL-16220
type: Story
summary: "[UI] Add new VM Template UI - Integrate with API"
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
release: [Minor Release Q3-2025]
parents: [SIMPL-2505]
created: 2025-07-31
updated: 2026-12-01
-->

# SIMPL-16220 - [UI] Add new VM Template UI - Integrate with API

> **Trace:** [SA04 · SIMPL-20583](../../../../README.md) (L0) › [SIMPL-20586](../../../README.md) (L1) › [SIMPL-20592](../../README.md) (L2) › [SIMPL-2505](../README.md) (Epic) › SIMPL-16220 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As an** Infrastructure Provider

**I want** a graphical interface in SIMPL-Open to create (add) new VM Templates

**So that** I can define reusable provisioning templates efficiently and consistently, interacting with the available backend services

—

**Acceptance Criteria – Positive Scenarios**

**AC1 – Successful Creation**

**Given** I am an authenticated Infrastructure Provider user with permission to create VM templates

**And** I have completed the "Add VM Template" form, filling-in all mandatory fields with data

**When** I click "Create"

**Then** the system must: validate the existence and format of input in mandatory fields locally (e.g., CPU and RAM amounts to be numeric)

**And** send a request to \`/templates\`

**And** receive a Created response

**And** display a success notification

—

**Acceptance Criteria – Negative Scenarios**

**AC2 – Form Validation Failure**

**Given** I attempt to create a template

**When** mandatory fields are empty or contain invalid format (e.g., CPU or RAM input not numeric)

**Then** the UI must prevent submission and display validation errors inline with the relevant fields

**AC3 – Backend GET Failure**

**Given** I make a request to fetch templates (dropdown data)

**When** the backend returns an error

**Then** an error message must be displayed in the UI

**AC4 – Internal Server Error**

**Given** I am an authenticated Infrastructure Provider user

**When** an unexpected server-side error occurs while processing the request

**Then** the system must return Internal Server Error

**AC5 – Backend Validation Error**

**And** I have completed the "Add VM Template" form, filling-in all mandatory fields with data

**When** I click "Create"

**And** the UI has validated the existence and format of input in mandatory fields locally (e.g., CPU and RAM amounts to be numeric)

**And** sent the request to \`/templates\`

**And** the backend/API rejects the request due to further backend validation processes

**Then** a meaningful error message regarding that specific validation error must be displayed in the UI

—

**Technical Details**

- Form must map directly to \`POST /templates\` and \`PUT /templates/ {templateId}\` payloads as defined in the OpenAPI spec
- Field validation rules (lengths, allowed values, numeric ranges) to follow both frontend and backend constraints
- Use optimistic UI updates only after receiving a success response
- Error handling to align with Problem type definitions in OpenAPI for each endpoint

—

**Dependencies**

- OpenAPI Spec: \[https://code.europa.eu/simpl/simpl-open/development/infrastructure/infrastructure-be/-/blob/develop/openapi/infrastructure-provisioning-api.yaml\]
- Backend endpoints:
- \`GET /templates\`
- \`POST /templates\`
- \`PUT /templates/{templateId}
- Related task: SIMPL-16761 – \[UI\] Add new VM Template – Design and development of UI

—

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2505 - A Provider creates a new VM template by providing its building blocks](../README.md) (Epic)

