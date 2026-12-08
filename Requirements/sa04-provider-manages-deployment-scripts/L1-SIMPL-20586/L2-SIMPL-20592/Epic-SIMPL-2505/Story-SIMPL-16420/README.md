<!--
key: SIMPL-16420
type: Story
summary: "[API] Add Cloud-init Configuration to a VM Template - Backend"
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
release: [Minor Release Q3-2025]
parents: [SIMPL-2505]
created: 2025-08-04
updated: 2026-12-01
-->

# SIMPL-16420 - [API] Add Cloud-init Configuration to a VM Template - Backend

> **Trace:** [SA04 · SIMPL-20583](../../../../README.md) (L0) › [SIMPL-20586](../../../README.md) (L1) › [SIMPL-20592](../../README.md) (L2) › [SIMPL-2505](../README.md) (Epic) › SIMPL-16420 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As an** Infrastructure Provider

**I want to** add a specific Cloud-init configuration (for VM Configurations, policies, or post-provisioning) directly to a VM Template

**So that** I can define the set of instructions for VMs created from that specific VM template.

—

**Acceptance Criteria – Positive Scenarios**

**AC1 – Successfully Add Configuration to a Template**

**Given** I am an authenticated Infrastructure Provider user

**And** a VM Template with a specific ID exists

**When** I send a request to add Cloud-init configuration for that VM Template

**Then** the system must associate the new configuration with the specified VM Template

**And** the system must return a success message confirming the addition.

—

**Acceptance Criteria – Negative Scenarios\***\*

**AC2 – VM Template Not Found**

**Given** \*\* I am an authenticated Infrastructure Provider user

**And** \*\* no template exists with a specific VM Template ID

**When** \*\* I send the request to add Cloud-init configuration for a VM Template with that VM Template ID

**Then** \*\* the system must return an error message.

—

**Technical Details**

Endpoints and Responses based on the OpenAPI Specs.

—

**Dependencies**

- **OpenAPI Spec**: \`\[https://code.europa.eu/simpl/simpl-open/development/infrastructure/infrastructure-be/-/blob/develop/openapi/infrastructure-provisioning-api.yaml\]\`
- The \`vm_templates\` database table must exist and be accessible.

—

**References**

- This API endpoint provides the backend functionality for the UI tasks related to adding VM Configurations, Policies, and Post-Provisioning operations within the VM Template creation flow.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2505 - A Provider creates a new VM template by providing its building blocks](../README.md) (Epic)

