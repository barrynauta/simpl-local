<!--
key: SIMPL-30530
type: Epic
summary: A Participant defines the execution container cluster of the distribution model of a data orchestration workflow
status: Defined
priority: Low
epic_name: A Participant defines the execution container cluster of the distribution model of a data orchestration workflow
requirement_type: [Functional]
parents: [SIMPL-30529]
children: [SIMPL-30787]
created: 2026-07-22
updated: 2026-12-01
-->

# SIMPL-30530 - A Participant defines the execution container cluster of the distribution model of a data orchestration workflow

> **Trace:** [SA01 · SIMPL-16074](../../../README.md) (L0) › [SIMPL-30520](../../README.md) (L1) › [SIMPL-30529](../README.md) (L2) › SIMPL-30530 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Participant defines the execution container cluster of the distribution model of a data orchestration workflow**

<!-- field: description -->
## Description

**As a** Participant

**I want to** define the execution container cluster of the distribution model of a data orchestration workflow

**so that** the workflow can run on the infrastructure scenario that matches my operational and business constraints.

**Acceptance Criteria**

**Given** I am authenticated as a Participant, with a role authorising the definition of data orchestration workflows

**And** I have defined a data orchestration workflow

**And** I have chosen distribution model compatible with the target execution container cluser

**Then** I am able to **configure** the target execution container cluster

**And** the selected execution container cluster is saved as part of the workflow configuration

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-30529 - Participant defines used execution container cluster](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-30787 - A Participant defines the execution container cluster of the distribution model of a data orchestration workflow](Story-SIMPL-30787/README.md) (Story)

