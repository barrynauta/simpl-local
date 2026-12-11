<!--
key: SIMPL-6110
type: Epic
summary: A Provider verifies the consumption access policies of an application resource consumption request
status: Defined
priority: Low
epic_name: A Provider verifies the consumption access policies of an application resource consumption request
requirement_type: [Functional]
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-6109]
children: [SIMPL-6111]
created: 2024-10-11
updated: 2026-12-01
-->

# SIMPL-6110 - A Provider verifies the consumption access policies of an application resource consumption request

> **Trace:** [BP09B · SIMPL-10773](../../../README.md) (L0) › [SIMPL-1368](../../README.md) (L1) › [SIMPL-6109](../README.md) (L2) › SIMPL-6110 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider verifies the consumption access policies of an application resource consumption request**

<!-- field: description -->
## Description

**As a** Provider

**I want** to automatically :

- Verify whether the Consumer complies with the consumption access policies of the application resource consumption as defined in the resource description;
- Inform the Consumer if they are not compliant with the consumption access policies.\
  **so that** I can make sure that the application resource is not accessed by an unauthorised Consumer

**Acceptance criteria**

**Given** an authenticated Consumer authorised to submit an application consumption request

**When** the Consumer submits an application consumption request related to a resource description

**and** the Provider is notified of the request

**Then** the Provider verifies the compliance of the Consumer with the consumption access policies in the resource description

**And** informs the Consumer about the result

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-6109 - A Provider verifies the consumption access policies of an application resource consumption request](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-6111 - Enforce Access policy](Story-SIMPL-6111/README.md) (Story)

