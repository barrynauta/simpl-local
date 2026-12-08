<!--
key: SIMPL-27042
type: Epic
summary: "A Provider updates a selected deployment script for a cloud resource"
status: Defined
priority: Low
epic_name: "A Provider updates a selected deployment script for a cloud resource"
requirement_type: [Functional]
parents: [SIMPL-24783]
created: 2026-04-29
updated: 2026-12-01
-->

# SIMPL-27042 - A Provider updates a selected deployment script for a cloud resource

> **Trace:** [SA04 · SIMPL-20583](../../../README.md) (L0) › [SIMPL-24782](../../README.md) (L1) › [SIMPL-24783](../README.md) (L2) › SIMPL-27042 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider updates a selected deployment script for a cloud resource**

<!-- field: description -->
## Description

**As a** Provider,

**I want to** update a following information of a selected deployment script for a cloud resource via UI or API:

**so that** cloud resources can be deployed using consistent and reusable setups, ensuring operational speed and scalability.

**Acceptance Criterion 1**:

**Given** I am authenticated as a Provider user with a role authorising deployment script management

**When** I update a selected deployment script for a cloud resource via UI or API

**And** select the output template for the chosen infrastructure service type

**And** the deployment script is not linked to a resource description,

**Then** Simpl-Open validates the input and stores the updated deployment script accordingly,

**And** Simpl-Open links the output template with the deployment script.

**Acceptance Criterion 2**:

**Given** I am authenticated as a Provider user with a role authorising deployment script management

**When** I update a selected deployment script for a cloud resource via UI or API

**And** select the output template for the chosen infrastructure service type

**And** the deployment script is linked to a resource description**,**

**Then** Simpl-Open validates the input,

**And** stores a new deployment script with a new deployment script ID

**And** Simpl-Open links the output template with the deployment script

**And** the previous deployment script remains retrievable.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24783 - A Provider updates a selected deployment script](../README.md) (L2 Requirement)

