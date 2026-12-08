<!--
key: SIMPL-17405
type: Story
summary: "[UI Integration] Adapt VM Template Form for OVH Specific Cloud Provider"
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
components: [Infrastructure Management]
release: [Minor Release Q3-2025]
parents: [SIMPL-2505]
created: 2025-08-25
updated: 2026-12-01
-->

# SIMPL-17405 - [UI Integration] Adapt VM Template Form for OVH Specific Cloud Provider

> **Trace:** [SA04 · SIMPL-20583](../../../../README.md) (L0) › [SIMPL-20586](../../../README.md) (L1) › [SIMPL-20592](../../README.md) (L2) › [SIMPL-2505](../README.md) (Epic) › SIMPL-17405 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**Context**:

- OVH requires other resource values instaed of the standard ones
  - Standard: OS, CPU,RAM
  - OVH: OS, Flavor, "Project ID", Region
  - Currently there is no UI to manage Cloud Provisioner Templates
    - These Cloud Provisioner Templates are preloaded
    - A Cloud Provisioner Template defines the resources and its boundaries
    - The resources and their boundaries may be specific to the used Cloud Environment/Cloud Provider

**As an** Infrastructure Provider

**I want** the "Add VM Template" form to dynamically change when I select a Cloud Environment that has "OVH" as the Cloud Provider

**So that** I can use OVH-specific details instead of the standard ones

**Acceptance Criteria – Positive Scenarios**

**AC1 – Show OVH Fields on Selection**

**Given** I am on the "Add VM Template" page

**When** I select the Cloud Provider OVH from the CSP's dropdown list

**Then** the UI should display the Cloud Environmment related to OVH

**And** display the Cloud Provisioner Templates related to OVH

**And** only display the OS field

**AC2 – Revert to Standard Fields**

**Given** I am on the "Add VM Template" page

**And** have selected a Cloud Environment that belongs to OVH

**When** I change the "Cloud Provider" dropdown to a different one

**Then** the UI changes dynamically

**And** the standard resource fields must become visible

**AC3 – Successfully Submit OVH Template**

**Given** I am on the "Add VM Template" page

**And** I have selected a Cloud Environment that belongs to OVH

**And** I have provided valid values for the fields on the form

**When** I submit the form

**Then** the UI must send a request to the API-backend (/templates) indicating that the OVH Environment has to be used including the provided fields

**And** a new VM Template must be stored with OVH-specific values taken from the Cloud Provisioner Templates

**And** I should see a success notification.

**Acceptance Criteria – Negative Scenarios**

**AC4 – Form Validation Failure**

**Given** I attempt to create a template

**When** mandatory fields are empty or contain invalid format

**Then** the UI must prevent submission and display validation errors inline with the relevant fields

**AC5 – Backend Rejects Submission**

**Given** I am on the "Add VM Template" page

**And** I have completed the "Add VM Template" form, filling-in all mandatory fields with data

**When** I click "Submit"

**And** the UI has validated the existence and format of input in mandatory fields locally

**And** sent the request to \`/templates\`

**And** the backend-API rejects the request due to further backend validation processes

**Then** the UI must display a user-friendly error message.

**AC6 – Internal Server Error**

**Given** I am an authenticated Infrastructure Provider user

**When** an unexpected server-side error occurs while processing the request

**Then** the system must return an error message.

**Technical Details**

- Related endpoints\
  -- GET /cloudProvisionerTemplates\
  -- GET /cloudProviders\
  -- POST /templates\
  -- GET /templates/{templateId}
- **Error Handling and Messages:** All responses must follow the OpenAPI Specs
- CSP's VM description:\
  -- OVH, required fields: projectId, region, flavor (those fields are described on the Cloud Provisioner Template) and os (selected by user through the UI)\
  -- Others, required fields:  cpuCore, ram, storage and os (all selected by the user)

**Dependencies**

- **OpenAPI Spec:** \`\[https://code.europa.eu/simpl/simpl-open/development/infrastructure/infrastructure-be/-/blob/develop/openapi/infrastructure-provisioning-api.yaml\]\`
- Completion of the backend story: SIMPL-17404

**UI Assumptions/Background**:

- Since these fields have a strong relation/dependency on the actual Cloud Provider and the UI is made for an "expert" in this area the assumptions are:
  - the UI does not enforce specific restrictions
  - basic/minimal validation is done in the backend (synchronous)
  - real validation is done during the provisioning process that interacts with the infrastructure API of the Cloud Provider (asynchronous)
  - if an error occurs the end-user is informed (currently by e-mail)
- So it is the responsibility of the Infrastructure Provider (as an expert) to fill in and test the specific values.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2505 - A Provider creates a new VM template by providing its building blocks](../README.md) (Epic)

