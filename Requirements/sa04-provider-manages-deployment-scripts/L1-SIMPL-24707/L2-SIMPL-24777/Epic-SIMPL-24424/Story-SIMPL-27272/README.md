<!--
key: SIMPL-27272
type: Story
summary: "[UI]Provider Updates a VM Template"
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
components: [Infrastructure Management]
release: [Major Release Q2-2026]
parents: [SIMPL-24424]
created: 2026-05-07
updated: 2026-12-01
-->

# SIMPL-27272 - [UI]Provider Updates a VM Template

> **Trace:** [SA04 · SIMPL-20583](../../../../README.md) (L0) › [SIMPL-24707](../../../README.md) (L1) › [SIMPL-24777](../../README.md) (L2) › [SIMPL-24424](../README.md) (Epic) › SIMPL-27272 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As an** Infrastructure Provider,

**I want** to update my VM Templates using automated versioning rules, based on whether they are linked to an active Resource Description **so that** I can introduce improvements to my infrastructure configurations without risking accidental service disruption to active offers.

###### **Acceptance Criteria – Positive Scenarios****AC1 – Update without active Resource Description (Direct Update VMT)**

- **Given** I am an authenticated Provider with management permissions
- **When** I update a VM Template
- **And** the associated Deployment script with the VM Template is **not** currently linked to an active Resource Description
- **Then** the system validates the input, automatically generates a new deployment script based on the updated VM template,
- **And** overwrites the existing deployment script.

**AC2 – Update with active Resource Description (Automated Versioning VMT)**

- **Given** I am an authenticated Provider with management permissions
- **When** I update a VM Template
- **And** the associated Deployment script with the VM Template **is** linked to an active Resource Description
- **Then** the system validates the input, creates a new, version of the VM template with the updates, with new ID
- **And** automatically generates a new deployment script with a new ID based on the new VM template
- **And** the previous versions remains fully intact and operational

**Acceptance Criteria – Negative Scenarios**

**AC3 – Unauthorised Access**

- **Given** I am a user without valid permissions
- **When** I attempt to update a VM template
- **Then** the system must return a denial message.

**AC4 – Invalid Data Validation**

- **Given** I am an authenticated Provider with management permissions
- **When** I attempt to update a VM template with invalid configurations (e.g., specs or missing mandatory fields)
- **Then** the system must reject the update

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24424 - A Provider updates the deployment script based on an update of the VM template](../README.md) (Epic)

