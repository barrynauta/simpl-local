<!--
key: SIMPL-31855
type: Epic
summary: A Consumer requests the reactivation of a suspended usage contract for an infrastructure resource
status: Defined
priority: Low
epic_name: A Consumer requests the reactivation of a suspended usage contract for an infrastructure resource
requirement_type: [Functional]
parents: [SIMPL-27793]
created: 2026-08-18
updated: 2026-12-04
-->

# SIMPL-31855 - A Consumer requests the reactivation of a suspended usage contract for an infrastructure resource

> **Trace:** [BP11 · SIMPL-27777](../../../README.md) (L0) › [SIMPL-27787](../../README.md) (L1) › [SIMPL-27793](../README.md) (L2) › SIMPL-31855 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Consumer requests the reactivation of a suspended usage contract for an infrastructure resource**

<!-- field: description -->
## Description

**As a** Consumer**,**

**I want to** reactivate a suspended usage contract via UI or API for an infrastructure resource,

**so that** I can gain access to the resource again.

**Acceptance Criteria**

**Given** I am authenticated as a Consumer

**And** I have access rights to manage usage contracts

**When** I request the reactivation of a suspended usage contract for an infrastructure resource via UI or API

**And** I provide an explanation for the breach of the usage contract

**And** I provide the contact information for receiving the instructions to access the resource with the new credentials

**Then** the Provider receives my reactivation request.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-27793 - A Consumer requests the reactivation of a suspended usage contract](../README.md) (L2 Requirement)

