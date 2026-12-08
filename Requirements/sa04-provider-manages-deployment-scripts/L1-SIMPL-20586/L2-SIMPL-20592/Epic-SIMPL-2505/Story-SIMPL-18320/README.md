<!--
key: SIMPL-18320
type: Story
summary: "[UI Integration] Edit VM Template"
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
parents: [SIMPL-2505]
created: 2025-09-12
updated: 2026-12-01
-->

# SIMPL-18320 - [UI Integration] Edit VM Template

> **Trace:** [SA04 · SIMPL-20583](../../../../README.md) (L0) › [SIMPL-20586](../../../README.md) (L1) › [SIMPL-20592](../../README.md) (L2) › [SIMPL-2505](../README.md) (Epic) › SIMPL-18320 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As an Infrastructure Provider**,

**I want to** be able to view, inspect, and modify my VM Templates

**So tha**t I can maintain an accurate overview and quickly correct or update templates as needed.

**Acceptance Criteria – Positive Scenarios**

**AC1 – Display a list of all VM Templates with the edit option**

**Given** I am an authenticated Infrastructure Provider user

**And** I am on the "VM Template List" page

**Then** all the VM Templates are displayed

**And** for each VM Template there is an edit icon

**AC2 – Edit dialog for a VM Template**

**Given** I am an authenticated Infrastructure Provider user

**And** I am on the "VM Template List" page

**When** I click on the edit icon next to a VM template in the list

**Then** the "Edit VM Template" dialog is shown

**And** this dialog displays all fields of the VM template

**And** the "VM Config", "Post Provisioning", "Policies" fields are editable

**AC3 – Edit dialog for a VM Template with changes submitted**

**Given** I am an authenticated Infrastructure Provider user

**And** the Edit VM Template dialog is active

**And** I have made changes to "VM Config", "Post Provisioning" or "Policies"

**When** I submit the changed values

**Then** the the changed values are **stored** in the system

**And** die edit dialog disappears

**And** the edited item in the "VM Template List" shows the new values

**AC4– Edit dialog for a VM Template closed without changes**

**Given** I am an authenticated Infrastructure Provider user

**And** the Edit VM Template dialog is active

**And** I have made no changes to "VM Config", "Post Provisioning" or "Policies"

**Then** the submit button is disabled

**And** only the close button is enabled

**AC5– Edit dialog for a VM Template canceled**

**Given** I am an authenticated Infrastructure Provider user

**And** the Edit VM Template dialog is active

**And** I have made changes to "VM Config", "Post Provisioning" or "Policies"

**When** the cancel button is pressed

**Then** all changed values are ignored

**And** the the Edit VM Template dialog is closed

**Acceptance Criteria – Negative Scenarios**

**AC6 – No "VM Templates" stored in the system**

**Given** I am an authenticated Infrastructure Provider user

**And** I am on the "VM Template List" page

**And** there are no "VM Templates" available

**Then** he page must display a message like "There are no VM Templates to show"

**AC7 – Change of used template**

**Given** I am an authenticated Infrastructure Provider user

**And** the Edit VM Template dialog is active

**And** there changes were made to "VM Config", "Post Provisioning" or "Policies"

**When** I submit the changed values

**And** the Backend detects that the change affects an used template

**Then** an error like "Template already in use" is displayed

**AC8 – Unauthorised Access**

**Given** a request is sent without a valid authentication token

**When** the API receives the request

**Then** the system must return an authentication error message.

**AC9 – Internal Server Error**

**Given** I am an authenticated Infrastructure Provider user

**When** I submit an updated template

**And** an unexpected server-side error occurs

**Then** the system must return an error response

**And** allow me to update again and to resubmit the changes

**Technical Details**

- UI Logic must map directly to \`GET /templates/{templateId}\` and \`PUT /templates/{templateId}\` payloads as defined in the OpenAPI spec
- UI Logic must comply with the following rules:\
  -- by clicking the \`Edit Icon\` of a specific VM Template, the model with all VM Template fields have to be populated through the \`GET /templates/{templateId}\`\
  -- with the VM Template model fully populate with the data from a specific VM Template, the only fields that can be changed are the ones related to **VM Config**, **Post Provisioning** and **Policies**\
  -- when clicking the submit button, the \`PUT /templates/{templateId}\` has to be called with its specific payload
- Use optimistic UI updates only after receiving a success response
- Error handling to align with Problem type definitions in OpenAPI for the endpoint
- SIMPL-18321 defines (for the backend) some restriction:\
  -- **ONLY** if there's no \`script_trigger\` related **OR** the status of all the related \`script_triggers\` are in the \`Decomissioned\` status **then** the VM Template can be updated/changed

—

**Dependencies**

- OpenAPI Spec: \[https://code.europa.eu/simpl/simpl-open/development/infrastructure/infrastructure-be/-/blob/develop/openapi/infrastructure-provisioning-api.yaml\]
- Backend endpoints:\
  -- \`PUT /templates/{templateId}\`\
  -- \`GET /templates/{templateId}\`

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2505 - A Provider creates a new VM template by providing its building blocks](../README.md) (Epic)

