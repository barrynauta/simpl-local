<!--
key: SIMPL-18326
type: Story
summary: "[API Implementation] Delete a specific Template"
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
parents: [SIMPL-2505]
created: 2025-09-12
updated: 2026-12-01
-->

# SIMPL-18326 - [API Implementation] Delete a specific Template

> **Trace:** [SA04 · SIMPL-20583](../../../../README.md) (L0) › [SIMPL-20586](../../../README.md) (L1) › [SIMPL-20592](../../README.md) (L2) › [SIMPL-2505](../README.md) (Epic) › SIMPL-18326 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As an** Infrastructure Provider

**I want** to delete a specific VM Template by selecting its ID

**So that** I can remove a specific offer that will not be anymore available for the consumers

**Acceptance Criteria – Positive Scenarios**

**AC1 – Successful removing of a VM Template**

**Given** I am an authenticated Infrastructure Provider user

**And** I have selected a VM template

**When** I send the request to delete the selected VM Template

**Then** the system must change the availability of the VM Template and its dependencies

**And** the system must return the appropriate success code (HTTP 204)

**Acceptance Criteria – Negative Scenarios**

**AC2 – Deletion of an used template**

**Given** I am an authenticated Infrastructure Provider user

**And** I have selected a VM template

**When** I send the request to delete the selected VM Template

**And** the Backend detects that the change affects an used template

**Then** the system must return an error code (HTTP 409)  indicating "Template already in use"

**AC3 - Unauthorised Access removing a VM Template**

**Given** a request for removing a VM Template is sent without a valid authentication token

**When** the API receives the request

**Then** the system must return 401 HTTP Unauthorised/token is missing or invalid response

**AC4 - Template not found removing a VM Template**

**Given** a request for removing a VM Template is sent

**And** the VM Template does not exist

**And** I am an authenticated Infrastructure Provider user

**When** the API receives the request

**Then** the system must return 404 HTTP VM Template is not found

**AC5 - Internal Server Error removing a VM Template**

**Given** a request for removing a VM Template is sent

**And** I am an authenticated Infrastructure Provider user

**When** the API receives the request

**And** an unhandled or unexpected occurs

**Then** the system must return 500 HTTP Internal Server Error with a traceable error message

###### Note:  Error code HTTP 409 is not fixed  as the final API review is not done (2025-09-23)

**Technical Description**:

- Defined API endpoint that need implementation
  - DELETE  /templates/{templateId}
- SIMPL-18321 defines (for the backend) some restriction:\
  -- **ONLY** if there's no \`script_trigger\` related **OR** the status of all the related \`script_triggers\` are in the \`Decomissioned\` status **then** the VM Template can be updated/changed
- Business logic for the \`DELETE /templates/{templateId}\`
  - The field \`active\` from the table \`template\` has to be set to **false**
  - The field \`valid\` from the table \`script\` has to be to **false**
  - The \`config_file\`, \`script_identify\` and \`template_component_map\` tables should be untouched
  - Any related file on the gitea has to be removed

**Dependencies**

- **OpenAPI Spec**: \`\[https://code.europa.eu/simpl/simpl-open/development/infrastructure/infrastructure-be/-/blob/develop/openapi/infrastructure-provisioning-api.yaml\]\`

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2505 - A Provider creates a new VM template by providing its building blocks](../README.md) (Epic)

