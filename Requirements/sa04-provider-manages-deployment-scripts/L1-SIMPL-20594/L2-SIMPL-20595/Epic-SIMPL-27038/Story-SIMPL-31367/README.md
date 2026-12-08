<!--
key: SIMPL-31367
type: Story
summary: "[UI][Integration] Provider creates a Deployment Script with a Output Template"
status: DevTeam PBI is ready for Implementation check
priority: High
to_integrate: "Yes"
components: [Infrastructure Management]
release: [Major Release Q4-2026]
parents: [SIMPL-27038]
created: 2026-08-10
updated: 2026-12-03
-->

# SIMPL-31367 - [UI][Integration] Provider creates a Deployment Script with a Output Template

> **Trace:** [SA04 · SIMPL-20583](../../../../README.md) (L0) › [SIMPL-20594](../../../README.md) (L1) › [SIMPL-20595](../../README.md) (L2) › [SIMPL-27038](../README.md) (Epic) › SIMPL-31367 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As an** Infrastructure Provider,

**I want to** create a new  Deployment Script and associating it with a Output Template through the Deployment Script Management UI,

**so that** I can publish a standardized, repeatable script for infra resources instances with the correct output template .

**Acceptance Criteria – Positive Scenarios**

**AC1 – Successful Creation of Deployment Script with Output template**

- **Given** I am an authenticated Provider with management permissions on the Deployment Script creation form
- **When** I enter the Deployment script details
- **And** I select the correct script type option from the mandatory Type dropdown
- **And** I assign an active Output Template from the template dropdown
- **And** I click submit
- **Then** SIMPL-Open validates and persists deployment script
- **And** displays a success notification banner confirming the asset has been registered.

**AC2 – Visibility in Deployment Script Data Grid**

- **Given** I am an authenticated Provider with management permissions on the Deployment Script management page
- **And** I have successfully created the Deployment Script
- **When** the system navigates back to the Deployment Script overview table
- **Then** the new entry immediately appears as a row in the data grid, correctly displaying its details.

**AC3 – Filtering Output Template Selection**

- **Given** I am an authenticated Provider with management permissions on the Deployment Script creation page creating a Deployment Script
- **And** I have selected a specific type as the Deployment Script Type
- **When** I attempt to associate an Output Template
- **Then** the UI dropdown filters out non-matching output templates with the selected type.

###### **Acceptance Criteria – Negative Scenarios****AC4 – Mandatory Script Type Selection Enforcement**

- **Given** I am an authenticated Provider with management permissions on the Deployment Script creation page creating a Deployment Script
- **When** I leave the "Type" attribute empty or unselected
- **And** I click submit
- **Then** the UI blocks submission
- **And** displays a red validation error message: *"Please select a Deployment Script Type."*

**AC5 – Mandatory Output Template Selection Enforcement**

- **Given** I am an authenticated Provider with management permissions on the Deployment Script creation page configuring a Deployment Script
- **And** I have selected a specific type as the Deployment Script Type
- **When** I attempt to associate an Output Template
- **And** there are non-matching output templates with the selected type
- **Then** I click "Submit". The form prevents submission and displays a red validation message: *"Please select an Output template."*
- **And** I can't proceed with creating the deployment script because this field is mandatory, and a matching output template must be created first.

**AC6 – Form Submission Blocked by Cloud Environment Linkage**

- **Given** I am an authenticated Provider with management permissions on the Deployment Script creation page creating a Deployment Script
- **And** I have selected a specific Cloud environment
- **And** I have selected a specific type as the Deployment Script Type
- **When** I attempt to associate an Output Template
- **And** there are non-matching output templates with the Cloud Provider selected
- **Then** I click "Submit". The form prevents submission and displays a red validation message: *"Please select an Output template."*
- **And** I can't proceed with creating the deployment script because this field is mandatory, and a matching output template must be created first.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-27038 - A Provider uploads a new deployment script for a VM \[Improvement\]](../README.md) (Epic)

