<!--
key: SIMPL-29370
type: Story
summary: "[UI][integration] UI-Backend Integration for Deployment Script Type Management"
status: DevTeam PBI is ready for Implementation check
priority: High
to_integrate: "Yes"
components: [Infrastructure Management]
release: [Minor Release Q3-2026]
parents: [SIMPL-24071]
created: 2026-06-29
updated: 2026-12-01
-->

# SIMPL-29370 - [UI][integration] UI-Backend Integration for Deployment Script Type Management

> **Trace:** [BP09B · SIMPL-10773](../../../../README.md) (L0) › [SIMPL-25305](../../../README.md) (L1) › [SIMPL-25306](../../README.md) (L2) › [SIMPL-24071](../README.md) (Epic) › SIMPL-29370 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

###### **Description****As an** Infrastructure Provider,

**I want to** create and manage new Deployment Script Types via a dedicated UI,

**so that** I can apply these classification "Type" attributes during future Deployment Script creation to effectively organize my Deployment Scripts.

###### **Acceptance Criteria – Positive Scenarios****AC1 – Successful Creation of new Deployment Script Type**

- **Given** I am an authenticated Provider with management permissions viewing the Deployment Script Type management page
- **When** I click the "Add New Type" button
- **And** I fill out the required data in the form
- **And** I Submit the form
- **Then** the platform successfully persists the new type attribute.
- **And** displays a success notification banner to confirm the new Deployment Script Type creation.

**AC2 – Visibility in Deployment Script Type Management**

- **Given** I am an authenticated Provider with management permissions, and I have successfully created a new Deployment Script Type
- **When** the system navigates back to the Deployment Script Type list/table view
- **Then** the new entry must immediately appear as a row in the data grid, showing its columns accurately mapped out.

**AC3 – Deletion of a Type**

- **Given** I am an authenticated Provider with management permissions viewing the Deployment Script Type management page
- **When** I identify a specific Deployment Script Type that I want to delete
- **And** I click its corresponding "Delete" button
- **And** I confirm the action inside the warning modal popup
- **Then** the system removes the Deployment Script Type from the management list and makes it unavailable for future Deployment Scripts.

###### **Acceptance Criteria – Negative Scenarios****AC4 – Mandatory Type fields validation on creation**

- **Given** I am an authenticated Provider with management permissions viewing the Deployment Script Type management page
- **When** I click the "Add New Type" button and fill out the type parameters but leave a mandatory field empty
- **And** I submit the form
- **Then** the UI must prevent the submission event
- **And** focus on the empty fields while displaying the red validation text: *"Please fill the mandatory fields."*

**AC5 – Unauthorised Access**

- **Given** I am a user without valid permissions
- **When** I attempt to view Deployment Script Type management page
- **Then** the system must return a denial message.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24071 - A Consumer deploys the application](../README.md) (Epic)

