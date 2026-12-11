<!--
key: SIMPL-29978
type: Epic
summary: "The Governance Authority checks the semantics of a new Resource description or a new version of a Resource Description [Extension Consent]"
status: Defined
priority: Low
epic_name: "The Governance Authority checks the semantics of a new Resource description or a new version of a Resource Description [Extension Consent]"
requirement_type: [Functional]
parents: [SIMPL-14749]
created: 2026-07-08
updated: 2026-12-01
-->

# SIMPL-29978 - The Governance Authority checks the semantics of a new Resource description or a new version of a Resource Description [Extension Consent]

> **Trace:** [BP05B · SIMPL-10768](../../../README.md) (L0) › [SIMPL-14687](../../README.md) (L1) › [SIMPL-14749](../README.md) (L2) › SIMPL-29978 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **The Governance Authority checks the semantics of a new Resource description or a new version of a Resource Description \[Extension Consent\]**

<!-- field: description -->
## Description

This extension aims to validate the resource description schema related to contract clause of the type 'Consent':

- If an access policy of type resource consent is assigned to the resource description, then there needs to be a contract clause of type consent to cover the resource consent assertion status changes. Optionally, a second contract clause of type consent to cover intended purpose can exist.
- If  an access policy of type contract consent is assigned to the resource description, then there needs to be a contract clause of type consent to cover the contract consent assertion status changes.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-14749 - The Governance Authority validates the semantics of a new Resource description or a new version of a Resource Description](../README.md) (L2 Requirement)

