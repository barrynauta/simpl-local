<!--
key: SIMPL-29982
type: Epic
summary: A Provider creates and links a contract consent assertion to the usage contract offer if the resource description has a contract consent policy
status: Defined
priority: Low
epic_name: A Provider creates and links a contract consent assertion to the usage contract offer if the resource description has a contract consent policy
requirement_type: [Functional]
parents: [SIMPL-29981]
created: 2026-07-08
updated: 2026-12-03
-->

# SIMPL-29982 - A Provider creates and links a contract consent assertion to the usage contract offer if the resource description has a contract consent policy

> **Trace:** [BP07 · SIMPL-10770](../../../README.md) (L0) › [SIMPL-16697](../../README.md) (L1) › [SIMPL-29981](../README.md) (L2) › SIMPL-29982 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider creates and links a contract consent assertion to the usage contract offer if the resource description has a contract consent policy**

<!-- field: description -->
## Description

**As a** Provider

**I want** to automatically perform following actions when the usage contract offer is created:

- Create a contract consent assertion if the resource description associated with the usage contract offer is linked to an access policy related to contract consent;
- Link the created contract consent assertion to the access policy.

**So that** I can ensure that the access to the data resource is aligned with the contract consent status.

**Acceptance criteria**

**Given** I am authenticated as Provider,

**When** I receive a request for a usage contract offer from a Consumer

**and** I have successfully validated the usage contract offer request

**and** the resource description is linked to an access policy related to contract consent

**then** Simpl-Open creates a contract consent assertion

**and** links the created contract consent assertion to the access policy

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-29981 - A Provider creates and links a contract consent assertion to the usage contract offer](../README.md) (L2 Requirement)

