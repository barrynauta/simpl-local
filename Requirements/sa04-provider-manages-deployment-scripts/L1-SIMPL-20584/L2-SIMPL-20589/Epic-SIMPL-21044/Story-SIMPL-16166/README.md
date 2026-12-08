<!--
key: SIMPL-16166
type: Story
summary: "[API] Fetch Component Limits for a Cloud Provisioner Template – Backend"
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
release: [Minor Release Q3-2025]
parents: [SIMPL-21044]
created: 2025-07-30
updated: 2026-12-01
-->

# SIMPL-16166 - [API] Fetch Component Limits for a Cloud Provisioner Template – Backend

> **Trace:** [SA04 · SIMPL-20583](../../../../README.md) (L0) › [SIMPL-20584](../../../README.md) (L1) › [SIMPL-20589](../../README.md) (L2) › [SIMPL-21044](../README.md) (Epic) › SIMPL-16166 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As an** Infrastructure Provider

**I want** to retrieve the hardware limits (CPU, RAM, storage) and available Operating Systems for a specific Cloud Provisioner Template

**So that** I can populate creation forms and enforce valid configuration ranges for that template, when creating new VM templates

—

**Acceptance Criteria – Positive Scenarios**

**AC1 – Retrieve Limits for an Existing Template**

**Given** I am an authenticated Infrastructure Provider user

**And** a Cloud Provisioner Template with a valid ID exists in the system

**When** I request the limits for that specific template ID

**Then** the system must return the correct hardware limits and the list of available operating systems

—

**Acceptance Criteria – Negative Scenarios**

**AC2 – Template Not Found**

**Given** I am an authenticated Infrastructure Provider user

**And** I provide a template ID that does not correspond to a previously created Cloud Provisioner Template

**When** I request the component limits

**Then** the system must return an error message indicating the template ID does not correspond to an existing Cloud Provisioner Template

**AC3 – Invalid ID Format**

**Given** I am an authenticated Infrastructure Provider user

**And** I provide a template ID in an invalid format

**When** I request the component limits

**Then** the system must return an error message indicating an invalid format.

**AC4 – Internal Server Error**

**Given** I am an authenticated user requesting limits for a valid template ID

**When** an unexpected server-side error occurs

**Then** the system must return a generic error message.

—

**Technical Details**

- **Endpoint**: \`GET /cloudProvisionerTemplates/ {cloudProvisionerTemplateId}\
  /componentLimits\`
- **Path Parameter**: \`cloudProvisionerTemplateId\`
- **Response Schema**: The response must conform to the \`ComponentLimitsResponse\` schema defined in the OpenAPI specification.
- **Validation**: The \`cloudProvisionerTemplateId\` path parameter must be validated for the correct format
- **Data Source**: Data is retrieved from the \`cloud_provisioner_templates\` table, potentially with joins to related tables for hardware limits and OS lists.
- **Error Handling**: All error responses must follow the OpenAPI specs.

—

**Dependencies**

- **OpenAPI Spec**: \`\[https://code.europa.eu/simpl/simpl-open/development/infrastructure/infrastructure-be/-/blob/develop/openapi/infrastructure-provisioning-api.yaml\]\`
- The database schema and data for \`cloud_provisioner_templates\` and their associated limits must be in place.

—

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-21044 - A Provider retrieves the details of an existing VM template](../README.md) (Epic)

