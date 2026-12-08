<!--
key: SIMPL-27045
type: Epic
summary: A Provider uploads a new output template
status: In Progress
priority: Low
epic_name: A Provider uploads a new output template
requirement_type: [Functional]
parents: [SIMPL-27044]
children: [SIMPL-30608]
created: 2026-04-29
updated: 2026-12-03
-->

# SIMPL-27045 - A Provider uploads a new output template

> **Trace:** [SA04 · SIMPL-20583](../../../README.md) (L0) › [SIMPL-27043](../../README.md) (L1) › [SIMPL-27044](../README.md) (L2) › SIMPL-27045 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider uploads a new output template**

<!-- field: description -->
## Description

**As a** Provider,

**I want to** upload a new output template for a specific infrastructure service type via UI or API

**so that** an output message ('output template') with instructions to access the resource (e.g. link to secure location with access credentials, connection details) can be sent to the Consumer after provisioning the related resource in a consistent way.

**Acceptance Criteria**:

**Given** I am authenticated as a Provider user with a role authorising deployment script management

**When** I upload a new output template for a specific infrastructure service type via UI or API

**Then** Simpl-Open stores the output template.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-27044 -  A Provider uploads a new output template](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-30608 - \[UI\] \[Integration\] for Output Template Management](Story-SIMPL-30608/README.md) (Story)

