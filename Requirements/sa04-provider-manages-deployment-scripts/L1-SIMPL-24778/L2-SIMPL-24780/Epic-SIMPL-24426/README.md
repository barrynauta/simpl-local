<!--
key: SIMPL-24426
type: Epic
summary: A Provider deactivates the deployment script related to a deactivated VM template
status: Defined
priority: Low
epic_name: A Provider deactivates the deployment script related to a deactivated VM template
requirement_type: [Functional]
parents: [SIMPL-24780]
children: [SIMPL-27947]
created: 2026-02-25
updated: 2026-12-01
-->

# SIMPL-24426 - A Provider deactivates the deployment script related to a deactivated VM template

> **Trace:** [SA04 · SIMPL-20583](../../../README.md) (L0) › [SIMPL-24778](../../README.md) (L1) › [SIMPL-24780](../README.md) (L2) › SIMPL-24426 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider deactivates the deployment script related to a deactivated VM template**

<!-- field: description -->
## Description

**As a** Provider,

**I want to** automatically deactivate a deployment script upon deactivation of the related VM template,

**so that** the deployment script related to the deactivated VM template cannot be referenced anymore in a resource description.

**Acceptance Criteria**

**Given** I am authenticated as a Provider user with a role authorising deployment script management,

**When** I deactivate a VM template via UI or API,

**And** there is no active resource description linked to the deployment script,

**Then** Simpl-Open sets the VM template status as "deactivated",

**And** Simpl-Open sets the deployment script status as "deactivated".

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24780 -  A Provider deactivates the deployment script related to a deactivated VM template](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-27947 - \[UI\] Automated Deactivation of Deployment Script upon VM Template Deactivation](Story-SIMPL-27947/README.md) (Story)

