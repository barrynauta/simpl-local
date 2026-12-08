<!--
key: SIMPL-17091
type: Story
summary: "[UI] Implement VM Template Configuration Interface – Integrate with Backend API"
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
components: [Infrastructure Management]
release: [Minor Release Q3-2025]
parents: [SIMPL-2505]
created: 2025-08-15
updated: 2026-12-01
-->

# SIMPL-17091 - [UI] Implement VM Template Configuration Interface – Integrate with Backend API

> **Trace:** [SA04 · SIMPL-20583](../../../../README.md) (L0) › [SIMPL-20586](../../../README.md) (L1) › [SIMPL-20592](../../README.md) (L2) › [SIMPL-2505](../README.md) (Epic) › SIMPL-17091 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As an** Infrastructure Provider

**I want** to define specific VM configurations (like network or firewall settings) in the UI

**So that** I can apply standardised, automated setups to new VMs using Cloud-init.

—

**Acceptance Criteria – Positive Scenarios**

**AC1 – Define a New VM Configuration**

**Given** I am creating a VM Template

**And** I have navigated to the "VM Configurations" section

**When** I enter Cloud-init configuration data into the provided textbox

**And** I save

**Then** the UI must send the configuration data to the backend API

**And** I must see a confirmation that the configuration has been saved successfully.

—

**Acceptance Criteria – Negative Scenarios**

**AC3 – Backend API Failure**

**Given** I have entered configuration data

**When** I attempt to save and the backend API returns an error

**Then** the UI must display an error message

—

**Technical Details**

- A dedicated UI section within the VM Template creation flow.
- API Integration: The UI will communicate with a backend endpoint defined in the OpenAPI Spec.

—

**Dependencies**

- **Backend**: A backend endpoint to receive and store Cloud-init VM configuration data must be available.
- **OpenAPI Spec**: \`\[https://code.europa.eu/simpl/simpl-open/development/infrastructure/infrastructure-be/-/blob/develop/openapi/infrastructure-provisioning-api.yaml\]\`

—

**References**

- **Design Task**: \[UI\] Design VM Configuration Interface

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2505 - A Provider creates a new VM template by providing its building blocks](../README.md) (Epic)

