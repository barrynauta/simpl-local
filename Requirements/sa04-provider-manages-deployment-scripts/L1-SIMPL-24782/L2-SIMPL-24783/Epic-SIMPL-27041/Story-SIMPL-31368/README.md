<!--
key: SIMPL-31368
type: Story
summary: "[UI][Integration] Provider updates a Output Template of a  Deployment Script"
status: DevTeam PBI is ready for Implementation check
priority: High
to_integrate: "Yes"
components: [Infrastructure Management]
release: [Major Release Q4-2026]
parents: [SIMPL-27041]
created: 2026-08-10
updated: 2026-12-03
-->

# SIMPL-31368 - [UI][Integration] Provider updates a Output Template of a  Deployment Script

> **Trace:** [SA04 · SIMPL-20583](../../../../README.md) (L0) › [SIMPL-24782](../../../README.md) (L1) › [SIMPL-24783](../../README.md) (L2) › [SIMPL-27041](../README.md) (Epic) › SIMPL-31368 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As an** Infrastructure Provider,

**I want to** update a given Deployment Script by associating it with a new Output Template through the Deployment Script Management UI,

**so that** I can publish a standardized, repeatable script for infra resources  instances with the correct output template .

**Acceptance Criteria – Positive Scenarios**

**AC1 – Successful Update of Deployment Script with Output template**

- **Given** I am an authenticated Provider with management permissions on the Deployment Script UI
- **When** I enter the Deployment script  update form
- **And** I view the current Output Template assigned
- **And** I assign an new active Output Template from the template dropdown and click submit
- **Then** SIMPL-Open validates and persists deployment script
- **And** displays a success notification banner confirming the asset has been updated.

**AC2 – Visibility in Deployment Script Data Grid**

- **Given** I am an authenticated Provider with management permissions on the Deployment Script management page
- **And** I have successfully updated a Deployment Script
- **When** the system navigates back to the Deployment Script overview table
- **Then** the entry immediately is updated and appears as a row in the data grid, correctly displaying its details.

**AC3 – Filtering Output Template Selection**

- **Given** I am an authenticated Provider with management permissions on the Deployment Script updating a Deployment Script
- **And**  I enter the Deployment script update form and I view the current Output Template assigned
- **And** I have selected a new type as the Deployment Script Type
- **When** I attempt to associate an Output Template
- **Then** the UI dropdown filters out non-matching output templates with the selected type.

###### **Acceptance Criteria – Negative Scenarios****AC5 – Mandatory Output Template Selection Enforcement**

- **Given** I am an authenticated Provider with management permissions on the Deployment Script page
- **And**  I enter the Deployment script update form and I view the current Output Template assigned
- **And** I have selected a specific type as the Deployment Script Type
- **When** I attempt to associate an Output Template
- **And** there are non-matching output templates with the selected type
- **Then** I click "Submit". The form prevents submission and displays a red validation message: *"Please select an Output template."*
- **And** I can't proceed with creating the deployment script because this field is mandatory, and a matching output template must be created first.

**AC6 – Form Submission Blocked by Cloud Environment Linkage**

- **Given** I am an authenticated Provider with management permissions on the Deployment Script creation page creating a Deployment Script
- **And** I have selected a specific type as the Deployment Script Type
- **When** I attempt to associate an Output Template
- **And** there are non-matching output templates with the Cloud Provider
- **Then** I click "Submit". The form prevents submission and displays a red validation message: *"Please select an Output template."*
- **And** I can't proceed with creating the deployment script because this field is mandatory, and a matching output template must be created first.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-27041 - A Provider updates a selected deployment script for a VM \[Improvement\]](../README.md) (Epic)

