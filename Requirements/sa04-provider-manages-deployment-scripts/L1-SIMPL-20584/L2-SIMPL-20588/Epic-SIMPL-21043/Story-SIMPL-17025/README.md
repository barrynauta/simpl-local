<!--
key: SIMPL-17025
type: Story
summary: "[UI] Fetch and Display List of VM Templates – Integrate with Backend API"
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
components: [Infrastructure Management]
release: [Minor Release Q3-2025]
parents: [SIMPL-21043]
created: 2025-08-13
updated: 2026-12-01
-->

# SIMPL-17025 - [UI] Fetch and Display List of VM Templates – Integrate with Backend API

> **Trace:** [SA04 · SIMPL-20583](../../../../README.md) (L0) › [SIMPL-20584](../../../README.md) (L1) › [SIMPL-20588](../../README.md) (L2) › [SIMPL-21043](../README.md) (Epic) › SIMPL-17025 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As an** Infrastructure Provider

**I want** to view the existing list of VM Templates in the SIMPL-Open User Interface

**So that** I can see existing templates without having to use the API directly

—

**Acceptance Criteria – Positive Scenarios**

**AC1 – Display All VM Templates**

**Given** I'm an authenticated Infrastructure Provider user and have accessed the "VM Templates" section in the UI

**When** the page loads successfully

**Then** the UI must retrieve and display the list of templates in a table view with at least: Name, Cloud Provisioner Template, Cloud Environment and Creation Date

**AC2 – Filtering Templates (Optional)**

**Given** I am viewing the list of VM Templates

**When** I enter a search term or filter criteria

**Then** the UI must display only the matching templates

**AC3 – No Templates Available**

**Given** I have accessed the "VM Templates" section

**When** the backend returns an empty array \`\[\]\`

**Then** the UI must display an empty state message such as “No templates available”

—

**Acceptance Criteria – Negative Scenarios**

**AC4 – Backend Failure**

**Given** I attempt to retrieve the template list

**When** the backend returns an error (401 or 500)

**Then** the UI must display a user-friendly error message

—

**Technical Details**

- Table view to display list of VM Templates with columns: Name, Cloud Provisioner Template, Cloud Environment, Creation Date
- Support backend-driven filtering via query parameters (see OpenAPI Spec)
- Include loading states and empty state display
- All API requests must include authentication token
- Error handling must follow UI error standards (toast, banner, or inline message)
- Align design with SIMPL-Open UI framework and style guidelines

—

**Dependencies**

- Backend: \`GET /templates\` endpoint operational and aligned with OpenAPI Spec
- OpenAPI Spec (full): \[https://code.europa.eu/simpl/simpl-open/development/infrastructure/infrastructure-be/-/blob/develop/openapi/infrastructure-provisioning-api.yaml\]
- DB schema: \`templates\` table

—

**References**

- Related Backend Story: \[API\] Fetch List of VM Templates – Backend - SIMPL-16169

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-21043 - A Provider retrieves all VM templates](../README.md) (Epic)

