<!--
key: SIMPL-27013
type: Story
summary: "[UI]Provider Updates a Deployment script"
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
components: [Infrastructure Management]
release: [Major Release Q2-2026]
parents: [SIMPL-24428]
created: 2026-04-28
updated: 2026-12-01
-->

# SIMPL-27013 - [UI]Provider Updates a Deployment script

> **Trace:** [SA04 · SIMPL-20583](../../../../README.md) (L0) › [SIMPL-24782](../../../README.md) (L1) › [SIMPL-24783](../../README.md) (L2) › [SIMPL-24428](../README.md) (Epic) › SIMPL-27013 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As an** Infrastructure Provider,

**I want** to update my Deployment Scripts using automated versioning rules, based on whether they are linked to an active Resource Description **so that** I can introduce improvements to my infrastructure configurations without risking accidental service disruption to active offers.

###### **Acceptance Criteria – Positive Scenarios****AC1 – Update without active Resource Description (Direct Update DS)**

- **Given** I am an authenticated Provider with management permissions
- **When** I Want to update a Deployment Script by adding a config.
- **And** the Deployment script is **not** currently linked to an active Resource Description
- **Then** the system validates the input
- **And** updates the existing Deployment script (overwrites)

**AC2 – Update with active Resource Description (Automated Versioning DS)**

- **Given** I am an authenticated Provider with management permissions
- **When** I update a Deployment Script by adding a config.
- **And** the Deployment script **is** linked to an active Resource Description
- **Then** I create a new Deploiment script
- **And** the system validates the input and automatically creates a new, independent version of the Deployment Script with new ID
- **And** the previous version remains fully intact and operational

**Acceptance Criteria – Negative Scenarios**

**AC3 – Unauthorised Access**

- **Given** I am a user without valid permissions
- **When** I attempt to update a deployment script
- **Then** the system must return a denial message.

**AC4 – Invalid Data Validation**

- **Given** I am an authenticated Provider with management permissions
- **When** I attempt to update an deployment script with invalid configurations (e.g., specs or missing mandatory fields)
- **Then** the system must reject the update

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24428 - A Provider updates a selected deployment script](../README.md) (Epic)

