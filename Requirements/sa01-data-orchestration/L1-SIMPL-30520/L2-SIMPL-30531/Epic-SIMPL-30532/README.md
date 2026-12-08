<!--
key: SIMPL-30532
type: Epic
summary: A Participant defines the distributed processing clusters of the sub-service distribution model of a data orchestration workflow
status: Defined
priority: Low
epic_name: A Participant defines the distributed processing clusters of the sub-service distribution model of a data orchestration workflow
requirement_type: [Functional]
parents: [SIMPL-30531]
created: 2026-07-22
updated: 2026-12-03
-->

# SIMPL-30532 - A Participant defines the distributed processing clusters of the sub-service distribution model of a data orchestration workflow

> **Trace:** [SA01 · SIMPL-16074](../../../README.md) (L0) › [SIMPL-30520](../../README.md) (L1) › [SIMPL-30531](../README.md) (L2) › SIMPL-30532 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Participant defines the distributed processing clusters of the sub-service distribution model of a data orchestration workflow**

<!-- field: description -->
## Description

**As a** Participant

**I want to** define the distributed processing cluster of the sub-service distribution model of a data orchestration workflow

**so that** distributed processing services can use an appropriate compute environment for large-scale execution.

**Acceptance Criteria**

**Given** I am authenticated as a Participant, with a role authorising the definition of data orchestration workflows

**And** I have defined a data orchestration workflow suitable for sub-service distribution

**And** I have chosen the sub-service distribution model

**Then** I am able to **configure** the target distributed processing cluster

**And** the selected distributed processing cluster is saved as part of the workflow configuration

**And** the workflow configuration can also include the distributed processing connection settings required for distributed processing during execution.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-30531 - Participant defines used sub-service distribution cluster](../README.md) (L2 Requirement)

