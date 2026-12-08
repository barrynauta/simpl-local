<!--
key: SIMPL-30608
type: Story
summary: "[UI] [Integration] for Output Template Management"
status: DevTeam PBI is ready for Implementation check
priority: High
to_integrate: "Yes"
components: [Infrastructure Management]
release: [Minor Release Q3-2026]
parents: [SIMPL-27045]
created: 2026-07-22
updated: 2026-12-01
-->

# SIMPL-30608 - [UI] [Integration] for Output Template Management

> **Trace:** [SA04 · SIMPL-20583](../../../../README.md) (L0) › [SIMPL-27043](../../../README.md) (L1) › [SIMPL-27044](../../README.md) (L2) › [SIMPL-27045](../README.md) (Epic) › SIMPL-30608 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As an** Infrastructure Provider,

**I want to** navigate to the Output Templates interface

**so that** I can  create new Output templates and be able to view and delete existing ones

**Note**:

INFRA_ADMIN role will grants management permissions to the authenticated Infrastructure Provider.

INFRA_DEPLOYER role will not grant management permissions to the authenticated Infrastructure Provider.

###### **Acceptance Criteria – Positive Scenarios****AC1 – Successful Output Template creation**

- **Given** I am an authenticated Infrastructure Provider with the INFRA_ADMIN role viewing the "Output Templates" page
- **When** I click the "Add Output Template" button
- **And** I select a Deployment Script Type
- **And** I complete the required metadata fields
- **And** I attach a valid Thymeleaf file
- **And** I click "Submit"
- **Then** the UI displays a success notification banner
- **And** the new Output Template immediately appears as a row in the active Output Templates table

**AC2 – Successful Output Template deletion**

- **Given** I am an authenticated Infrastructure Provider with INFRA_ADMIN role viewing the active table on "Output Templates" UI page
- **When** I click the "action" button for a given Output Template
- **And** I select a "delete",and confirm
- **Then** the UI displays a success notification banner
- **And** the output template is deleted and immediately appears as a row in the Output Templates inactive table.

**AC3 – Successful Output Template detail view**

- **Given** I am an authenticated Infrastructure Provider with INFRA_ADMIN role viewing the active table on "Output Templates" UI page
- **When** I click the "action" button for a given Output Template
- **And** I select a "detail"
- **Then** the UI displays the correspondent Output template details

**Acceptance Criteria – Negative Scenarios**

**AC4 – Unauthorised Access**

- **Given**  I am an authenticated Infrastructure Provider user without the INFRA_ADMIN role
- **When** I attempt to view  "Output Templates" UI page
- **Then** the system must return a denial message.

**AC5 – Validation Error on Invalid File Upload**

- **Given** I am an authenticated Infrastructure Provider with INFRA_ADMIN role viewing the "Add Template" form
- **When** I attempt to upload a file with an unsupported file extension.
- **Then** the upload dropzone highlights in an error state
- **And** displays an inline message: *"Invalid file type. Please upload a valid Thymeleaf template file."*

**AC6 – Form Submission Blocked on Missing Deployment Script Type**

- **Given** I am an authenticated Infrastructure Provider with INFRA_ADMIN role filling out the "Add Output Template" form
- **When** I attach a Output template *Thymeleaf*  file
- **And** leave the "Deployment Script Type" dropdown unselected
- **And** I click "Submit"
- **Then** the form prevents submission
- **And** displays a red validation message: *"Please select a Deployment Script Type."*

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-27045 - A Provider uploads a new output template](../README.md) (Epic)

