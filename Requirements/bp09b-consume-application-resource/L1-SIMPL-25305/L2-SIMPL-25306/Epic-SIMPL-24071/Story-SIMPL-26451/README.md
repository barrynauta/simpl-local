<!--
key: SIMPL-26451
type: Story
summary: "[UI][Integration] UI–Backend Integration for Deployment Script “Type” Attribute"
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
release: [Major Release Q2-2026]
parents: [SIMPL-24071]
created: 2026-04-17
updated: 2026-12-01
-->

# SIMPL-26451 - [UI][Integration] UI–Backend Integration for Deployment Script “Type” Attribute

> **Trace:** [BP09B · SIMPL-10773](../../../../README.md) (L0) › [SIMPL-25305](../../../README.md) (L1) › [SIMPL-25306](../../README.md) (L2) › [SIMPL-24071](../README.md) (Epic) › SIMPL-26451 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As an** Provider,

**I want to** classify my Deployment Scripts using a new "Type" attribute (e.g., VM, VM_APP) during creation,

**so that** I can more effectively organize, identify, and manage my scripts within the SIMPL-Open platform.

###### **Acceptance Criteria – Positive Scenarios****AC1 – Successful inclusion of Type during creation**

- **Given** I am on the Deployment Script creation page
- **When** I fill out the form
- **And** I select a value from the new "Type" dropdown (e.g., VM or VM_APP)
- **And** I click "Create"
- **Then** the deployment script is successfully created and persisted in the system.

**AC2 – Visibility in Deployment Script table**

- **Given** I have created a Deployment Script with a specified "Type"
- **When** I navigate to the Deployment Script list/table view
- **Then** I see a new column titled "Type"
- **And** the corresponding type value is correctly displayed for each deployment script.

###### **Acceptance Criteria – Negative Scenarios****AC3 – Submission without Type selection**

- **Given** I am on the Deployment Script creation page
- **When** I leave the "Type" attribute empty or unselected
- **And** I click "Create"
- **Then** the UI must prevent submission
- **And** display a validation error message: "Please select a Deployment Script Type."

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24071 - A Consumer deploys the application](../README.md) (Epic)

