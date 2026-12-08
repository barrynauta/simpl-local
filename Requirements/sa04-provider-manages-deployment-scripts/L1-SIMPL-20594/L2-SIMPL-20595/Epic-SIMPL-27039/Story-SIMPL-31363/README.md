<!--
key: SIMPL-31363
type: Story
summary: "[UI][Integration] Provider creates a Cloud-Native PostgreSQL Deployment Script"
status: DevTeam PBI is ready for Implementation check
priority: High
to_integrate: "Yes"
components: [Infrastructure Management]
release: [Major Release Q4-2026]
parents: [SIMPL-27039]
created: 2026-08-10
updated: 2026-12-03
-->

# SIMPL-31363 - [UI][Integration] Provider creates a Cloud-Native PostgreSQL Deployment Script

> **Trace:** [SA04 · SIMPL-20583](../../../../README.md) (L0) › [SIMPL-20594](../../../README.md) (L1) › [SIMPL-20595](../../README.md) (L2) › [SIMPL-27039](../README.md) (Epic) › SIMPL-31363 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As an** Infrastructure Provider,

**I want to** create a new Deployment Script dedicated to cloud-native PostgreSQL provisioning through the Deployment Script management UI,

**so that** I can publish a standardized, repeatable script blueprint for deploying PostgreSQL database instances when the respective offer is requested.

###### **Acceptance Criteria – Positive Scenarios****AC1 – Successful Creation of PostgreSQL Deployment Script**

- **Given** I am an authenticated Provider with management permissions on the Deployment Script creation form
- **When** I enter the Deployment script details
- **And** I select the correct script type for DBaaS option from the mandatory **Type** dropdown
- **And** I assign an active DBaaS  **Output Template** from the template dropdown
- **And** I click submit
- **Then** the simpl-Open validates and persists the PostgreSQL deployment script
- **And** displays a success notification banner confirming the asset has been registered.

**AC2 – Visibility in Deployment Script Data Grid**

- **Given**  I am an authenticated Provider with management permissions on the Deployment Script management page
- **And** I have successfully created the PostgreSQL Deployment Script
- **When** the system navigates back to the Deployment Script overview table
- **Then** the new entry immediately appears as a row in the data grid, correctly displaying its details.

**AC3 – Filtering Output Template Selection**

- **Given**  I am an authenticated Provider with management permissions on the Deployment Script creation page configuring a PostgreSQL Deployment Script
- **And** I have selected DBaaS as the Deployment Script Type
- **When** I attempt to associate an Output Template
- **Then** the UI dropdown filters out non-matching output templates with the selected type.

###### **Acceptance Criteria – Negative Scenarios****AC4 – Mandatory Script Type Selection Enforcement**

- **Given** I am an authenticated Provider with management permissions on the Deployment Script creation page configuring a PostgreSQL Deployment Script
- **When** I leave the "Type" attribute empty or unselected
- **And** I click submit
- **Then** the UI blocks submission
- **And** displays a red validation error message: *"Please select a Deployment Script Type."*

**AC5 – Mandatory Output Template Selection Enforcement**

- **Given**  I am an authenticated Provider with management permissions on the Deployment Script creation page configuring a PostgreSQL Deployment Script
- **And** I have selected DBaaS as the Deployment Script Type
- **When** I attempt to associate an Output Template
- **And** there are non-matching output templates with the selected type.
- **Then** I click "Submit". The form prevents submission and displays a red validation message: *"Please select an Output template."*
- **And**  I can't proceed with creating the deployment script because this field is mandatory, and a matching output template must be created first.

**AC6 – Form Submission Blocked by Cloud Environment Linkage**

- **Given**  I am an authenticated Provider with management permissions on the Deployment Script creation page configuring a PostgreSQL Deployment Script
- **And** I have selected DBaaS as the Deployment Script Type
- **When** I attempt to associate an Output Template
- **And** there are non-matching output templates with the Cloud Provider.
- **Then** I click "Submit". The form prevents submission and displays a red validation message: *"Please select an Output template."*
- **And**  I can't proceed with creating the deployment script because this field is mandatory, and a matching output template must be created first.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-27039 - A Provider uploads a new deployment script for a cloud resource](../README.md) (Epic)

