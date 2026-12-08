<!--
key: SIMPL-16167
type: Story
summary: "[API] Add new VM Template - Backend"
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
release: [Minor Release Q3-2025]
parents: [SIMPL-2505]
created: 2025-07-30
updated: 2026-12-01
-->

# SIMPL-16167 - [API] Add new VM Template - Backend

> **Trace:** [SA04 · SIMPL-20583](../../../../README.md) (L0) › [SIMPL-20586](../../../README.md) (L1) › [SIMPL-20592](../../README.md) (L2) › [SIMPL-2505](../README.md) (Epic) › SIMPL-16167 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As an** Infrastructure Provider

**I want** to create a reusable VM Template via the Infrastructure Management API

**So that** I can later use it for consistent VM provisioning across multiple cloud environments

—

**Acceptance Criteria – Positive Scenarios:**

**AC1 – Create VM Template with valid input**

**Given** I am an authenticated user with permission to create VM Templates

**When** I submit a request to add a new VM template

**And** All the mandatory fields are filled

**Then** SIMPL-Open must validate the existence of input on mandatory fields input

**And** store the VM Template

**And** generates a deployment script and links it to the template

**And** Return a success message

—

**Acceptance Criteria – Negative Scenarios:**

**AC2 – Duplicate template name**

**Given** a VM Template with a specific name already exists

**When** I submit a new template with the same name

**Then** the SIMPL Open must return an error message

**And** shall not save the new duplicated template

**AC3 – Missing or invalid required fields**

**Given** the request body is missing required fields or violates schema rules

**When** I submit the POST \`/templates\` request

**Then** the system must return an error describing the invalid fields.

**AC4 – Internal error**

**Given** an unexpected server error occurs while processing the request

**When** I submit the POST \`/templates\` request

**Then** the system must return an error

**And** Ensure no data is saved in the scripts table

**And** Write a detailed and accurate log entry to support traceability and auditing

—

**Technical Details (authoritative, derived from OpenAPI spec):**

- **Endpoint:** \`POST /templates\`
- **OperationId:** \`createTemplate\`
- **Request body schema:** \`TemplateRequest\`\
  -- check OpenAPI spec to validate mandatory and optional fields
- **Success response:** \`201 Created\` → \`TemplateResponse\` check OpenAPI spec to match object structure.
- **Error Handling:**\
  -- check OpenAPI spec to validate HTTP errors\
  -- Log failures with timestamp, user info, and trace ID
- **Validation Rules (functional contract; enforced server-side):**\
  -- Validate \`name\`, \`cloudProvisionerTemplateId\`, and \`cloudEnvironmentId\` presence (per \`TemplateRequest\`).\
  -- Validate hardware & OS against the linked Cloud Provisioner Template constraints (per examples in spec):\
  --- CPU: \`minCpu ≤ cpuCores ≤ maxCpu\`\
  --- RAM: \`minRam ≤ ram ≤ maxRam\`\
  --- Storage: \`minStorage ≤ storage ≤ maxStorage\`\
  --- OS must be one of \`os\[\]\` in the selected Cloud Provisioner Template.\
  --- Validate referenced component IDs exist and are accessible by the caller’s organisation scope.
- **Script construction (contractual outcome, not UI-driven):**\
  -- On successful template creation, generate and persist a deployment script (see \`TemplateResponse.payload.templateScript\`).\
  -- \`templateScript.scriptIdentify.deploymentScriptId\` must be present in the response when creation succeeds.
- **Security:**\
  -- Token-based authentication is mandatory.

—

**References:**

- [OpenAPI spec](https://code.europa.eu/simpl/simpl-open/development/infrastructure/infrastructure-be/-/blob/develop/openapi/infrastructure-provisioning-api.yaml) (authoritative): \`infrastructure-provisioning-api.yaml\` → **POST /templates**, \`TemplateRequest\`, \`TemplateResponse\`, \`Problem\`.
- Related schemas: \`CloudProvisionerTemplate\`, \`Component\`, \`Template\`, \`TemplateListResponse\`, \`ComponentLimitsResponse\`.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2505 - A Provider creates a new VM template by providing its building blocks](../README.md) (Epic)

