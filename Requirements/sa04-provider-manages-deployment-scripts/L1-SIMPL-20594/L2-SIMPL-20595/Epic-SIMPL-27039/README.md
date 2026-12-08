<!--
key: SIMPL-27039
type: Epic
summary: A Provider uploads a new deployment script for a cloud resource
status: In Progress
priority: Low
epic_name: A Provider uploads a new deployment script for a cloud resource
requirement_type: [Functional]
parents: [SIMPL-20595]
children: [SIMPL-31363, SIMPL-31365]
created: 2026-04-29
updated: 2026-12-03
-->

# SIMPL-27039 - A Provider uploads a new deployment script for a cloud resource

> **Trace:** [SA04 · SIMPL-20583](../../../README.md) (L0) › [SIMPL-20594](../../README.md) (L1) › [SIMPL-20595](../README.md) (L2) › SIMPL-27039 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider uploads a new deployment script for a cloud resource**

<!-- field: description -->
## Description

**As a** Provider,

**I want to** upload a new deployment script via UI or API for a cloud resource

**so that** infrastructure resources can be deployed using consistent and reusable setups, ensuring operational speed and scalability.

**Acceptance Criterion 1:**

**Given** I am authenticated as a Provider user with a role authorising deployment script management

**When** I upload a new deployment script via UI or API for a cloud resource

**And** select the output template for the chosen infrastructure service type

**Then** Simpl-Open stores the deployment script

**And** Simpl-Open links the output template with the deployment script

**Acceptance Criterion 2:**

**Given** I am authenticated as a Provider user with a role authorising deployment script management

**When** I upload a new deployment script via UI or API for an already up and running cloud resource

**And** select the output template for the chosen infrastructure service type

**Then** Simpl-Open stores the deployment script

**And** Simpl-Open links the output template with the deployment script

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-20595 - A Provider uploads a new deployment script](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-31363 - \[UI\]\[Integration\] Provider creates a Cloud-Native PostgreSQL Deployment Script](Story-SIMPL-31363/README.md) (Story)
- 🔗 [SIMPL-31365 - \[UI\]\[Integration\] Provider creates a Cloud-Native K8S Deployment Script](Story-SIMPL-31365/README.md) (Story)

