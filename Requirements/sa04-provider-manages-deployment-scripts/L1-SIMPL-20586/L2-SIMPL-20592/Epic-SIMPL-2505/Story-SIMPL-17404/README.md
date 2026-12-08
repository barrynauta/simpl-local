<!--
key: SIMPL-17404
type: Story
summary: "[API Implementation] Support OVH-Specific VM Template Creation"
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
components: [Infrastructure Management]
release: [Minor Release Q3-2025]
parents: [SIMPL-2505]
created: 2025-08-25
updated: 2026-12-01
-->

# SIMPL-17404 - [API Implementation] Support OVH-Specific VM Template Creation

> **Trace:** [SA04 · SIMPL-20583](../../../../README.md) (L0) › [SIMPL-20586](../../../README.md) (L1) › [SIMPL-20592](../../README.md) (L2) › [SIMPL-2505](../README.md) (Epic) › SIMPL-17404 (Story)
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

**I want to** create a special type of VM Template for OVH

**So that** I can accurately model OVH's unique provisioning requirements, when creating VM Templates

—

**Acceptance Criteria – Positive Scenarios**

**AC1 – Successfully Create an OVH-Specific VM Template**

**Given** I am an authenticated Infrastructure Provider user

**And** I send a request to create a new VM Template indicating it is for OVH

**And** the input data includes the required "cloudEnvironmentId", "cloudProvisionerTemplateId", "name", "components" and "os" values

**When** the system processes the request

**Then** a new VM Template must be stored related to all the OVH fields.

**And** the system must return 201 HTTP OK.

—

**Acceptance Criteria – Negative Scenarios**

**AC2 – Missing OVH-Specific Fields**

**Given** I am an authenticated Infrastructure Provider user

**And** I send a request to create an OVH-specific VM Template but does not send all the mandatory fields

**When** the system processes the request

**Then** it must return 400 HTTP  bad request with message indicating the required fields are missing.

**AC3 – Wrong Cloud Provider**

**Given** I am an authenticated Infrastructure Provider user

**And**  I send a request to create an OVH-specific VM Template but selected another Cloud Provider (eg. IONOS)

**When**  the system processes the request

**Then**  it must return 400 HTTP  bad request with message indicating the required fields are missing.

**AC4 – Unauthorised Access**

**Given** a request is sent without a valid authorisation token

**When** the API receives the request

**Then** the system must return 401 HTTP Unauthorized/token is missing or invalid response

**AC5 – Internal Server Error**

**Given** I am an authenticated Infrastructure Provider user

**When** an unexpected server-side error occurs while storing the template

**Then** the system must return 500 HTTP Internal Server Error with a traceable error message.

—

**Technical Details**

- **Error Handling and Messages:** All responses must follow the OpenAPI Specs (link below)
- **Endpoint:** The existing endpoint for creating VM Templates: POST /templates
- All the required backend entities have to be updated to comply with OVH.

—

**Dependencies**

- **OpenAPI Spec:** \`\[https://code.europa.eu/simpl/simpl-open/development/infrastructure/infrastructure-be/-/blob/develop/openapi/infrastructure-provisioning-api.yaml\]\`

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2505 - A Provider creates a new VM template by providing its building blocks](../README.md) (Epic)

