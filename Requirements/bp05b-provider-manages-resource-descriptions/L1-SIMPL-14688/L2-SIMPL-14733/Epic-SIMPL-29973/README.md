<!--
key: SIMPL-29973
type: Epic
summary: A Provider assigns access policies related to resource consent to a new resource description via UI
status: Defined
priority: Low
epic_name: A Provider assigns access policies related to resource consent to a new resource description via UI
requirement_type: [Functional]
parents: [SIMPL-14733]
children: [SIMPL-34175]
created: 2026-07-08
updated: 2026-12-01
-->

# SIMPL-29973 - A Provider assigns access policies related to resource consent to a new resource description via UI

> **Trace:** [BP05B · SIMPL-10768](../../../README.md) (L0) › [SIMPL-14688](../../README.md) (L1) › [SIMPL-14733](../README.md) (L2) › SIMPL-29973 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider assigns access policies related to resource consent to a new resource description via UI**

<!-- field: description -->
## Description

**As a** Provider

**I want** to assign access policies related to resource consent to a new resource description via UI

**So that** I can ensure that the access to the new resource description and the underlying resource is aligned the resource consent status.

**Acceptance criteria**

**Given** I am authenticated as a Provider

**and** I have a role authorising the management of resource descriptions

**and** I am creating a new resource description

**When** I reach the step "Access policies - resource consent" in the wizard

**and** I retrieve the list of resource consent assertions

**and** I select one of the resource consent assertions to use in the access policy

**Then** Simpl-Open creates an access policy related to resource consent

**and** links the selected resource consent assertion to the access policy

**and** assigns the access policy related to resource consent to the new resource description.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-14733 - A Provider assigns access policies to a new Resource description](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-34175 - \[UI\] Configure Resource Consent Access Policy for Resource Descriptions](Story-SIMPL-34175/README.md) (Story)

