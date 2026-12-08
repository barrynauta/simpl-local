<!--
key: SIMPL-30003
type: Epic
summary: A Provider verifies the resource consent status of the resource from the data consumption request
status: Defined
priority: Low
epic_name: A Provider verifies the resource consent status of the resource from the data consumption request
requirement_type: [Functional]
parents: [SIMPL-30002]
created: 2026-07-09
updated: 2026-12-02
-->

# SIMPL-30003 - A Provider verifies the resource consent status of the resource from the data consumption request

> **Trace:** [BP09A · SIMPL-10772](../../../README.md) (L0) › [SIMPL-30001](../../README.md) (L1) › [SIMPL-30002](../README.md) (L2) › SIMPL-30003 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider verifies the resource consent status of the resource from the data consumption request**

<!-- field: description -->
## Description

**As a** Provider,

**I want** to automatically :

- Verify whether the status of the resource consent assertion linked to the resource description for which the data resource consumption is requested is active;
- Inform the Consumer if status of the resource consent assertion is not active.

**so that** I can ensure that the data resource is not accessed by a Consumer if the resource consent assertion is not active

**Acceptance criteria**

**Given** I am a Provider

**and** a resource description with a linked resource consent assertion

**When** I receive a data consumption request related to that resource description from a Consumer

**Then** I verify whether the status of the resource consent assertion linked to the resource description for which the data resource consumption is requested is active

**and** inform the Consumer if status of the resource consent assertion is not active

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-30002 - A Provider verifies the resource consent status during a data consumption request](../README.md) (L2 Requirement)

