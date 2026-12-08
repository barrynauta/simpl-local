<!--
key: SIMPL-33454
type: Story
summary: "[HPC] Provider Creates an HPC Cluster Deployment Script"
status: DevTeam PBI is ready for Implementation check
priority: High
to_integrate: "Yes"
components: [Infrastructure Management]
release: [Major Release Q4-2026]
affected_release: [Major Release Q4-2026]
parents: [SIMPL-27239]
created: 2026-09-16
updated: 2026-12-03
-->

# SIMPL-33454 - [HPC] Provider Creates an HPC Cluster Deployment Script

> **Trace:** [SA04 · SIMPL-20583](../../../../README.md) (L0) › [SIMPL-20594](../../../README.md) (L1) › [SIMPL-20595](../../README.md) (L2) › [SIMPL-27239](../README.md) (Epic) › SIMPL-33454 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As an** Infrastructure Provider,

**I want to** create a new Deployment Script dedicated to HPC Cluster provisioning through the Deployment Script Management UI,

**so that** I can publish a standardized, repeatable script for deploying High-Performance Computing cluster instances when the respective offer is requested.

**Acceptance Criteria – Positive Scenarios**

**AC1 – Successful Creation of HPC Cluster Deployment Script**

- Given I am an authenticated Provider with management permissions on the Deployment Script management creation form
- When I enter the Deployment script details
- And I select the correct script type for HPC option from the mandatory Type dropdown
- And I assign an active HPC Output Template from the template dropdown
- And I upload the script file
- And I click submit
- Then Deployment script manager persists the HPC Cluster deployment script
- And displays a success notification banner confirming the asset has been registered.

**AC2 – Visibility in Deployment Script Data Grid**

- Given I am an authenticated Provider with management permissions on the Deployment Script management page
- And I have successfully created the HPC Cluster Deployment Script
- When the system navigates back to the Deployment Script overview table
- Then the new entry immediately appears as a row in the data grid, correctly displaying its details.

For context, this story reflects the Deployment Script creation flow and is aligned with R58 Case 1 (IaC to set up a HPC cluster).

**Useful links:**

\[REDACTED\]

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-27239 - A Provider uploads a new deployment script for a cloud resource \[Extension\]](../README.md) (Epic)

