<!--
key: SIMPL-27947
type: Story
summary: "[UI] Automated Deactivation of Deployment Script upon VM Template Deactivation"
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
components: [Infrastructure Management]
release: [Minor Release Q3-2026]
parents: [SIMPL-24426]
created: 2026-05-20
updated: 2026-12-01
-->

# SIMPL-27947 - [UI] Automated Deactivation of Deployment Script upon VM Template Deactivation

> **Trace:** [SA04 · SIMPL-20583](../../../../README.md) (L0) › [SIMPL-24778](../../../README.md) (L1) › [SIMPL-24780](../../README.md) (L2) › [SIMPL-24426](../README.md) (Epic) › SIMPL-27947 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As an** Infrastructure Provider,

**I want** a Deployment Script to be automatically deactivated when its related VM Template is deactivated

**and** there are no active Resource Descriptions linked to it,

**so that** inactive Deployment Scripts cannot be reused for future Resource Descriptions.

**Acceptance Criteria – Positive Scenarios**

**AC1 – Deactivation Sequence (No Active Links)**

- **Given** I am an authenticated Provider with management permissions
- **And** a specific active VM Template is linked to a Deployment Script
- **And** this Deployment Script is not currently linked to any active Resource Description
- **When** I deactivate the VM Template via the UI
- **Then** the system successfully deactivates the VM Template
- **And** automatically deactivates the associated Deployment Script,

**Acceptance Criteria – Negative Scenarios**

**AC2 – Deactivation Sequence (Active Links)**

- **Given** I am an authenticated Provider with management permissions
- **And** a specific active VM Template is linked to a Deployment Script
- **And** this Deployment Script is currently linked to at least one active Resource Description
- **When** I deactivate the VM Template via the UI
- **Then** the system does not permit the VM Template deactivation
- **And** does not deactivate the associated Deployment Script,

**AC3 – Unauthorised Access**

- **Given** I am a user without valid permissions
- **When** I attempt to deactivate a VM template
- **Then** the system must return a denial message.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24426 - A Provider deactivates the deployment script related to a deactivated VM template](../README.md) (Epic)

