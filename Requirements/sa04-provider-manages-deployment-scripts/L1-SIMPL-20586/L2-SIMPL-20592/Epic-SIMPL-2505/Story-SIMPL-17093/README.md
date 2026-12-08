<!--
key: SIMPL-17093
type: Story
summary: "[UI] Implement Template Policies Interface – Integrate with Backend API"
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
components: [Infrastructure Management]
release: [Minor Release Q3-2025]
parents: [SIMPL-2505]
created: 2025-08-15
updated: 2026-12-01
-->

# SIMPL-17093 - [UI] Implement Template Policies Interface – Integrate with Backend API

> **Trace:** [SA04 · SIMPL-20583](../../../../README.md) (L0) › [SIMPL-20586](../../../README.md) (L1) › [SIMPL-20592](../../README.md) (L2) › [SIMPL-2505](../README.md) (Epic) › SIMPL-17093 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As an** Infrastructure Provider

**I want** to define policies of a VM (e.g., setting user limits or storage quotas) in the UI

**So that** I can enforce governance and operational rules on newly created VMs.

—

**Acceptance Criteria – Positive Scenarios**

**AC1 – Define a New Policy**

**Given** I am creating a VM Template

**And** I have navigated to the "Policies" section

**When** I fill out the policy form (Name and Description text fields, and Rules textbox) with data

**And** I save the template

**Then** the UI must send the policy data (as a Cloud-init configuration) to the backend API

**And** I must see a confirmation that the policy has been saved successfully.

—

**Acceptance Criteria – Negative Scenarios**

**AC2 – Backend API Failure**

**Given** I have entered policy data

**When** I attempt to save and the backend API returns an error

**Then** the UI must display an error message

—

**Technical Details**

- A dedicated UI section for Policies with structured input fields
- API Integration: The UI will communicate with a backend endpoint

—

**Dependencies**

- **Backend**: A backend endpoint to receive and store policy configurations must be available.
- **OpenAPI Spec**: \`\[https://code.europa.eu/simpl/simpl-open/development/infrastructure/infrastructure-be/-/blob/develop/openapi/infrastructure-provisioning-api.yaml\]\`

—

**References**

- **Design Task**: \[UI\] Design Policies Interface

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2505 - A Provider creates a new VM template by providing its building blocks](../README.md) (Epic)

