<!--
key: SIMPL-29383
type: Epic
summary: A Provider verifies the consumption access policies of a data resource consumption request
status: Defined
priority: Low
epic_name: A Provider verifies the consumption access policies of a data resource consumption request
requirement_type: [Functional]
parents: [SIMPL-29382]
created: 2026-06-29
updated: 2026-12-01
-->

# SIMPL-29383 - A Provider verifies the consumption access policies of a data resource consumption request

> **Trace:** [BP09A · SIMPL-10772](../../../README.md) (L0) › [SIMPL-29381](../../README.md) (L1) › [SIMPL-29382](../README.md) (L2) › SIMPL-29383 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider verifies the consumption access policies of a data resource consumption request**

<!-- field: description -->
## Description

**As a** Provider

**I want** to automatically :

- Verify whether the Consumer complies with the consumption access policies of the data resource consumption as defined in the resource description;
- Inform the Consumer if they are not compliant with the consumption access policies.\
  so that I can make sure that the data resource is not accessed by an unauthorised Consumer

**Acceptance criteria**

**Given** an authenticated Consumer authorised to submit a data consumption request

**When** the Consumer submits a data consumption request related to a resource description

**and** the Provider is notified of the request

**Then** the Provider verifies the compliance of the Consumer with the consumption access policies in the resource description

**And** informs the Consumer about the result

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-29382 - A Provider verifies the consumption access policies of a data resource consumption request](../README.md) (L2 Requirement)

