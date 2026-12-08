<!--
key: SIMPL-32740
type: Story
summary: Provider Creates an HPC VM Client Deployment Script
status: DevTeam PBI is ready for Implementation check
priority: Medium
to_integrate: "Yes"
components: [Infrastructure Management]
release: [Major Release Q4-2026]
parents: [SIMPL-27240]
created: 2026-09-04
updated: 2026-12-03
-->

# SIMPL-32740 - Provider Creates an HPC VM Client Deployment Script

> **Trace:** [SA04 · SIMPL-20583](../../../../README.md) (L0) › [SIMPL-20594](../../../README.md) (L1) › [SIMPL-20595](../../README.md) (L2) › [SIMPL-27240](../README.md) (Epic) › SIMPL-32740 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As an** Infrastructure Provider,

**I want** to create a new Deployment Script resource HPC VM enabled client through the Deployment Script Management UI,

**so that** I can publish a standardized, repeatable script for infra resources instances of a bundle consisting of a VM and a client application (post-configuration) that establishes a secure connection to the configured HPC cluster

Acceptance Criteria

AC1 – Successful Creation of Deployment Script with Output template

- Given I am an authenticated Provider with management permissions on the Deployment Script creation form
- When I enter the Deployment script details
- And I select the correct script type option from the mandatory Type dropdown
- And I assign an active Output Template from the template dropdown
- And I upload the script file.
- And I click submit
- Then SIMPL-Open persists deployment script
- And displays a success notification banner confirming the asset has been registered.

AC2 – Visibility in Deployment Script Data Grid

- Given I am an authenticated Provider with management permissions on the Deployment Script management page
- And I have successfully created the Deployment Script HPC VM enabled client
- When the system navigates back to the Deployment Script overview table
- Then the new entry immediately appears as a row in the data grid, correctly displaying its details.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-27240 - A Provider uploads a new deployment script for a VM \[Extension\]](../README.md) (Epic)

