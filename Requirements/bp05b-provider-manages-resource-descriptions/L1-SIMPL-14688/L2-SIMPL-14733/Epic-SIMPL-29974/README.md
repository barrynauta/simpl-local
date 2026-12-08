<!--
key: SIMPL-29974
type: Epic
summary: A Provider assigns access policies related to contract consent to a new resource description via UI
status: Defined
priority: Low
epic_name: A Provider assigns access policies related to contract consent to a new resource description via UI
requirement_type: [Functional]
parents: [SIMPL-14733]
created: 2026-07-08
updated: 2026-12-01
-->

# SIMPL-29974 - A Provider assigns access policies related to contract consent to a new resource description via UI

> **Trace:** [BP05B · SIMPL-10768](../../../README.md) (L0) › [SIMPL-14688](../../README.md) (L1) › [SIMPL-14733](../README.md) (L2) › SIMPL-29974 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider assigns access policies related to contract consent to a new resource description via UI**

<!-- field: description -->
## Description

**As a** Provider

**I want** to assign access policies related to contract consent to a new resource description via UI

**So that** I can ensure that the access to the new resource description and the underlying resource is aligned the contract consent status.

**Acceptance criteria**

**Given** I am authenticated as a Provider

**and** I have a role authorising the management of resource descriptions

**and** I am creating a new resource description

**When** I reach the step "Access policies - resource consent" in the wizard

**and** I create an access policy related to resource consent

**and** I indicate that contract consent is required for each new usage contract

**Then** Simpl-Open creates an access policy related to contract consent

**and** assigns the access policy related to contract consent to the new resource description.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-14733 - A Provider assigns access policies to a new Resource description](../README.md) (L2 Requirement)

