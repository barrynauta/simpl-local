<!--
key: SIMPL-29097
type: Epic
summary: A Provider verifies the access policies of an infrastructure resource consumption request
status: Defined
priority: Low
epic_name: A Provider verifies the access policies of an infrastructure resource consumption request
requirement_type: [Functional]
parents: [SIMPL-29096]
created: 2026-06-24
updated: 2026-12-01
-->

# SIMPL-29097 - A Provider verifies the access policies of an infrastructure resource consumption request

> **Trace:** [BP08 · SIMPL-10771](../../../README.md) (L0) › [SIMPL-29095](../../README.md) (L1) › [SIMPL-29096](../README.md) (L2) › SIMPL-29097 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider verifies the access policies of an infrastructure resource consumption request**

<!-- field: description -->
## Description

**As a** Provider,

**I want** to automatically :

- Verify whether the Consumer complies with the consumption access policies of the infrastructure resource consumption as defined in the resource description.
- Inform the Consumer if they are not compliant with the access policies.

**so that** I can make sure that the infrastructure resource is not accessed by an unauthorised Consumer

**Acceptance criteria**

**Given** an authenticated Consumer authorised to submit an infrastructure consumption request

**When** the Consumer submits an infrastructure consumption request related to a resource description

**and** the Provider is notified of the request

**Then** the Provider verifies the compliance of the Consumer with the consumption access policies in the resource description

**And** inform the Consumer about the result

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-29096 - A Provider verifies the access policies of an infrastructure resource consumption request](../README.md) (L2 Requirement)

