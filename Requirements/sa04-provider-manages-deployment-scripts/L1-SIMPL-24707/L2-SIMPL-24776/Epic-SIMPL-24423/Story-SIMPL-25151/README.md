<!--
key: SIMPL-25151
type: Story
summary: "[UI][Integration] Integrate UI with Backend to copy a VM Template"
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
components: [Infrastructure Management]
release: [Major Release Q2-2026]
parents: [SIMPL-24423]
created: 2026-03-16
updated: 2026-12-01
-->

# SIMPL-25151 - [UI][Integration] Integrate UI with Backend to copy a VM Template

> **Trace:** [SA04 · SIMPL-20583](../../../../README.md) (L0) › [SIMPL-24707](../../../README.md) (L1) › [SIMPL-24776](../../README.md) (L2) › [SIMPL-24423](../README.md) (Epic) › SIMPL-25151 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As an** Infrastructure Provider,

**I want** to have a "Copy" option for my existing VM Templates,

**So that** I can quickly create new variations of a configuration without filling out the entire form from scratch.

**Acceptance Criteria – Positive Scenarios**

**AC1 – Successful Template Duplication**

**Given** I am an authenticated Infrastructure Provider user

**And** I have a role Infrastructure Provider Admin

**And** I am on the VM Template list view

**When** I click the "Copy" menu for a specific template by accessing the "..." feature

**Then** the system must send a request to POST /templates/{templateId}/copy

**And** receive a 200 Created response

**And** update the Template List with the newly duplicated template

**And** display a success notification: "VM Template copied successfully."

**Acceptance Criteria – Negative Scenarios**

**AC2 – Unauthenticated Access**

**Given** I am not authenticated

**When** I try to open the  "VM Template Management" page

**Then** the UI must point to the login page.

**AC3 – Unauthorised Access**

**Given** I am authenticated

**And** I do not have the INFRA_ADMIN role

**When** I try to open the  "VM Template Management" page

**Then** I can't open it.

**AC4 – Internal Server Error**

**Given** I am an authenticated Infrastructure Provider user

**And** I have a role Infrastructure Provider Admin

**When** I click "Copy" and an unexpected server-side error occurs

**Then** the system must display an error response to the user.

**Technical Details:**

- UI must map to POST /templates/{templateId}/copy and refresh the table.
- Use optimistic UI updates only after receiving a success response
- Error handling to align with Problem type definitions in OpenAPI for each endpoint

Dependencies

- **OpenAPI Spec**: \[https://code.europa.eu/simpl/simpl-open/development/infrastructure/infrastructure-be/-/blob/develop/openapi/infrastructure-provisioning-api.yaml\]
- **Backend Endpoint**: POST /templates/{templateId}/copy

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24423 - A Provider updates a VM template](../README.md) (Epic)

