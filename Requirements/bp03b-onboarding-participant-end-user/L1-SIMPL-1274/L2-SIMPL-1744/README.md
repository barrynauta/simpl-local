<!--
key: SIMPL-1744
type: L2 Requirement
summary: Ensure RBAC compliance
status: Defined
priority: Low
impact_on: Requirements
published: "Yes"
requirement_type: [Functional]
requirement_priority: Must
components: [IAA]
parents: [SIMPL-1274]
created: 2024-07-03
updated: 2026-12-01
-->

# SIMPL-1744 - Ensure RBAC compliance

> **Trace:** [BP03B · SIMPL-10766](../../README.md) (L0) › [SIMPL-1274](../README.md) (L1) › SIMPL-1744 (L2)
>
> **L2 Requirement** · PUBLISHED IN WEB SITE: **Yes** · Requirement Type: **Functional** · Requirement priority: **Must** · Impact on: **Requirements**

<!-- field: description -->
## Description

Simpl shall provide an API that:

- given an authenticated credential of a data space participant end user checks if the end user has a given role (or a set of roles).
- given an authenticated credential of a data space participant end user, returns the set of roles assigned to the user.
- given an authenticated credential of a data space participant end user and a requested Agent functionality (e.g. web API endpoint, UI page, ...) checks if the end user has the authorisation to access the functionality based upon its assigned roles.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-1274 - Access control - end users to agent](../README.md) (L1 Requirement)

