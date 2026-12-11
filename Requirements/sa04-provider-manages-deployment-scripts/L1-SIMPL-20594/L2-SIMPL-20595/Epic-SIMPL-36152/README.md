<!--
key: SIMPL-36152
type: Epic
summary: A Provider uploads a new deployment script for an infrastructure resource that is only accessible through VPN
status: In Progress
priority: Low
epic_name: A Provider uploads a new deployment script for an infrastructure resource that is only accessible through VPN
requirement_type: [Functional]
parents: [SIMPL-20595]
created: 2026-11-03
updated: 2026-12-03
-->

# SIMPL-36152 - A Provider uploads a new deployment script for an infrastructure resource that is only accessible through VPN

> **Trace:** [SA04 · SIMPL-20583](../../../README.md) (L0) › [SIMPL-20594](../../README.md) (L1) › [SIMPL-20595](../README.md) (L2) › SIMPL-36152 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider uploads a new deployment script for an infrastructure resource that is only accessible through VPN**

<!-- field: description -->
## Description

**As a** Provider

**I want** to upload a new deployment script via UI or API for an infrastructure resource that is only accessible through VPN

**So that** infrastructure resources can be deployed using consistent and reusable setups, ensuring operational speed and scalability

**and** the infrastructure resource is accessible in a secure way through VPN

**Acceptance criteria**

**Given** I am authenticated as a Provider user with a role authorising deployment script management

**When** I upload a new deployment script via UI or API for an infrastructure resource that is only accessible through VPN

**and** select the output template for the chosen infrastructure service type

**Then** Simpl-Open stores the deployment script

**and** Simpl-Open links the output template with the deployment script

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-20595 - A Provider uploads a new deployment script](../README.md) (L2 Requirement)

