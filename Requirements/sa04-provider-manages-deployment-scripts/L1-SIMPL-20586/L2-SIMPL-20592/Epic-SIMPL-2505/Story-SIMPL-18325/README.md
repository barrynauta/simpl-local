<!--
key: SIMPL-18325
type: Story
summary: "[UI Integration] VM Template Delete with Backend Side"
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
parents: [SIMPL-2505]
created: 2025-09-12
updated: 2026-12-01
-->

# SIMPL-18325 - [UI Integration] VM Template Delete with Backend Side

> **Trace:** [SA04 · SIMPL-20583](../../../../README.md) (L0) › [SIMPL-20586](../../../README.md) (L1) › [SIMPL-20592](../../README.md) (L2) › [SIMPL-2505](../README.md) (Epic) › SIMPL-18325 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As an** Infrastructure Provider

**I want** a graphical interface to remove a specific VM Template

**So that** I can manage my templates efficiently and consistently

**Acceptance Criteria – Positive Scenarios**

**AC1 – Successful Removal**

**Given** I am an authenticated Infrastructure Provider user

**And** I am on the "VM Template List" page

**And** I have selected a VM Template from the VM Template list

**When** I click the "Delete Icon"

**Then** the UI must send a request to the backend

**And** the backend deletes the template

**And** the UI receives a positive response

**And** display a success notification

**And** refresh the list of displayed VM Templates

**And** the the list no longer shows the deleted template

**Acceptance Criteria – Negative Scenarios**

**AC2 – Delete of used template**

**Given** a template is already in use

**When** I click the delete button

**Then** the Backend detects that the change affects a used template

**And** an error "Template already in use" is displayed

**AC3 – Unauthorised Access**

**Given** a request is sent without a valid authentication token

**When** the API receives the request

**Then** the system must return an authentication error message.

**AC4 – Internal Server Error**

**Given** I am an authenticated Infrastructure Provider user

**When** I delete a template

**And** an unexpected server-side error occurs

**Then** the system must display an error response

**Technical Details**

- UI Logic must map directly to \`DELETE /templates/{templateId}\` payloads as defined in the OpenAPI spec
- Use optimistic UI updates only after receiving a success response
- Error handling to align with Problem type definitions in OpenAPI for the endpoint
- SIMPL-18321 defines (for the backend) some restriction:\
  -- **ONLY** if there's no \`script_trigger\` related **OR** the status of all the related \`script_triggers\` are in the \`Decomissioned\` status **then** the VM Template can be updated/changed

—

**Dependencies**

- OpenAPI Spec: \[https://code.europa.eu/simpl/simpl-open/development/infrastructure/infrastructure-be/-/blob/develop/openapi/infrastructure-provisioning-api.yaml\]
- Backend endpoint: DELETE /templates/{templateId}

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2505 - A Provider creates a new VM template by providing its building blocks](../README.md) (Epic)

