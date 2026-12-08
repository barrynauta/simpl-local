<!--
key: SIMPL-18321
type: Story
summary: "[API Implementation] Edit VM Template"
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
parents: [SIMPL-2505]
created: 2025-09-12
updated: 2026-12-01
-->

# SIMPL-18321 - [API Implementation] Edit VM Template

> **Trace:** [SA04 · SIMPL-20583](../../../../README.md) (L0) › [SIMPL-20586](../../../README.md) (L1) › [SIMPL-20592](../../README.md) (L2) › [SIMPL-2505](../README.md) (Epic) › SIMPL-18321 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As** an Infrastructure Provider

**I want to** fetch and edit a specific VM Template by changing the components related

**So that** I can quickly fix any issue with the VM Template without creating a new one

**Acceptance Criteria – Positive Scenarios**

**AC1 – Successful fetching a VM Template**

**Given** I am an authenticated Infrastructure Provider user

**And** I have chosen a VM template for fetching

**When** the API receives the request to fetch the chosen VM template

**Then** the system must send back all the details of the chosen VM template

**And** the system must return a success message.

**AC2 – Successful editing a VM Template**

**Given** I am an authenticated Infrastructure Provider user

**And** I have chosen a VM template for editing

**When** I send the request with the new components for the selected VM Template

**Then** the system must store the edited VM Template with its new components and the related deployment script remains unchanged

**And** the system must return a success message

**Acceptance Criteria – Negative Scenarios**

**AC3 - Unauthorised Access fetching a VM Template**

**Given** a request for fetching a VM Template is sent without a valid authentication token

**When** the API receives the request

**Then** he system must return 401 HTTP Unauthorised/token is missing or invalid response

**AC4 - Template not found fetching a VM Template**

**Given** a request for fetching a VM Template is sent

**And** the VM Template does not exist

**And** I am an authenticated Infrastructure Provider user

**When** the API receives the request

**Then** the system must return 404 HTTP VM Template is not found

**AC5 - Internal Server Error fetching a VM Template**

**Given** a request for fetching a VM Template is sent

**And** I am an authenticated Infrastructure Provider user

**When** the API receives the request

**And** an unhandled or unexpected occurs

**Then** the system must return 500 HTTP Internal Server Error with a traceable error message

**AC6 - Unauthorised Access editing a VM Template**

**Given** a request for editing a VM Template is sent without a valid authentication token

**When** the API receives the request

**Then** the system must return 401 HTTP Unauthorised/token is missing or invalid response

**AC7 - Template not found editing a VM Template**

**Given** a request for editing a VM Template is sent

**And** the VM Template does not exist

**And** I am an authenticated Infrastructure Provider user

**When** the API receives the request

**Then** the system must return 404 HTTP VM Template is not found.

**AC8 - Internal Server Error editing a VM Template**

**Given** a request for editing a VM Template is sent

**And** I am an authenticated Infrastructure Provider user

**When** the API receives the request

**And** an unhandled or unexpected occurs

**Then** the system must return 500 HTTP Internal Server Error with a traceable error message

**AC9 - Constraint violated editing a VM Template**

**Given** a request for editing a VM Template is sent

**And** the defined constraint (see technical description) is violated

**And** I am an authenticated Infrastructure Provider user

**When** the API receives the request

**Then** the system must return 400 HTTP with invalid input message.

**Technical Description**:

- Defined API endpoints that need implementations
  - **Fetching a VM Template**: GET /templates/{templateId}
  - **Editing a VM Template**: PUT /templates/{templateId}
- **Constraint**
  - **ONLY** if there's no \`script_trigger\` related **OR** the status of all the related \`script_triggers\` are in the \`Decomissioned\` status **then** the VM Template can be updated
- Business logic for the \`PUT /templates/{templated}\`
  - Only the components (VM Config, Post Provisioning and Policies) can be changed
  - The related \`deployment_script_id\` remains the same
  - The \`config_file\` is updated with the new configuration
  - The mentioned constraint needs to be enforced

**Dependencies**

- **OpenAPI Spec**: \`\[https://code.europa.eu/simpl/simpl-open/development/infrastructure/infrastructure-be/-/blob/develop/openapi/infrastructure-provisioning-api.yaml\]\`

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2505 - A Provider creates a new VM template by providing its building blocks](../README.md) (Epic)

