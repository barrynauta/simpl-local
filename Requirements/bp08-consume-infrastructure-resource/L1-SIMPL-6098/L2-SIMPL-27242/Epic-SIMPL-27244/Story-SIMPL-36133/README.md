<!--
key: SIMPL-36133
type: Story
summary: "[UI][integration][Credencial portal] Consumer sends a renewal Credentials request for a given infrastructure resource via Consumer Agent Credentials portal"
status: PBI Defined
priority: High
components: [Infrastructure Management]
release: [Major Release Q4-2026]
parents: [SIMPL-27244]
created: 2026-11-03
updated: 2026-12-03
-->

# SIMPL-36133 - [UI][integration][Credencial portal] Consumer sends a renewal Credentials request for a given infrastructure resource via Consumer Agent Credentials portal

> **Trace:** [BP08 · SIMPL-10771](../../../../README.md) (L0) › [SIMPL-6098](../../../README.md) (L1) › [SIMPL-27242](../../README.md) (L2) › [SIMPL-27244](../README.md) (Epic) › SIMPL-36133 (Story)
>
> **Story** · ⚪ **Planned**

<!-- field: description -->
## Description

**As a** Consumer,

**I want to** authenticate and navigate the Consumer Agent Credentials Portal and access a given Infrastructure Resources row,

**so that** I can request a credential renewal

**Acceptance Criteria – Positive Scenarios**

AC1 – Authenticated Portal Dashboard Navigation

- Given I am an authenticated Consumer navigating the Consumer Agent Credentials Portal
- When I view the main layout structure
- Then I am presented with a dashboard featuring "Resources".

AC2 – Resources Workspace Data Grid & Row Actions

- Given I am on the Resources dashboard
- When the data grid renders my managed Resources
- Then it displays five columns: Action, Contract ID, Date , Status and Observation.
- And opening the row action menu it exposes an option: "Renewal".

AC3 – Consumer clicks "Renewal" Action and request is submitted

- Given I am an authenticated Consumer viewing the Resources table
- When I open the row action menu for a specific item and select "Renewal"
- Then the application sends a renewal request for the given resource
- And displays UI success notification for sending the request.

**Acceptance Criteria – Negative Scenarios**

AC4 – Consumer clicks "Renewal" Action and request is  not submitted

- Given I am an authenticated Consumer viewing the Resources table
- When I open the row action menu for a specific item and select "Renewal"
- Then the application cannot send a renewal request for the given resource
- And displays UI failed notification for sending the request.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-27244 - A Consumer submits a renewal request for infrastructure consumption](../README.md) (Epic)

