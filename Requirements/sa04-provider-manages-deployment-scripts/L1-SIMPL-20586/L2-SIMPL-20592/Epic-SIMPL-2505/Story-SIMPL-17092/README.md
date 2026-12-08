<!--
key: SIMPL-17092
type: Story
summary: "[UI] Implement Template Post-Provisioning Operations Interface – Integrate with Backend API"
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
components: [Infrastructure Management]
release: [Minor Release Q3-2025]
parents: [SIMPL-2505]
created: 2025-08-15
updated: 2026-12-01
-->

# SIMPL-17092 - [UI] Implement Template Post-Provisioning Operations Interface – Integrate with Backend API

> **Trace:** [SA04 · SIMPL-20583](../../../../README.md) (L0) › [SIMPL-20586](../../../README.md) (L1) › [SIMPL-20592](../../README.md) (L2) › [SIMPL-2505](../README.md) (Epic) › SIMPL-17092 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As an** Infrastructure Provider

**I want** to define post-provisioning scripts (e.g., for installing applications) in the UI

**So that** I can automate the final setup of a VM after it has been provisioned.

—

**Acceptance Criteria – Positive Scenarios**

**AC1 – Define a New Post-Provisioning Script**

**Given** I am creating a VM Template

**And** I have navigated to the "Post-Provisioning Operations" section

**When** I enter a script into the provided textbox

**And** I save the template

**Then** the UI must send the script data to the backend API

**And** I must see a confirmation that the script has been saved successfully.

—

**Acceptance Criteria – Negative Scenarios**

**AC2 – Backend API Failure on Save**

**Given** I have entered data in the textboxes and text fields

**When** I attempt to save and the backend API returns an error

**Then** the UI must display an error message

—

**Technical Details**

- A dedicated UI section for Post-Provisioning Operations.
- API Integration: The UI will communicate with a backend endpoint
- Display appropriate loading and feedback states to the user.

—

**Dependencies**

- **Backend**: A backend endpoint to receive and store post-provisioning scripts must be available.
- **OpenAPI Spec**: \`\[https://code.europa.eu/simpl/simpl-open/development/infrastructure/infrastructure-be/-/blob/develop/openapi/infrastructure-provisioning-api.yaml\]\`

—

**References**

- **Design Task**: \[UI\] Design Post-Provisioning Operations Interface

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2505 - A Provider creates a new VM template by providing its building blocks](../README.md) (Epic)

