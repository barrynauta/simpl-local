<!--
key: SIMPL-24780
type: L2 Requirement
summary: " A Provider deactivates the deployment script related to a deactivated VM template"
status: Defined
priority: Low
published: "Yes"
requirement_type: [Functional]
parents: [SIMPL-24778]
children: [SIMPL-24426]
created: 2026-03-04
updated: 2026-12-01
-->

# SIMPL-24780 -  A Provider deactivates the deployment script related to a deactivated VM template

> **Trace:** [SA04 · SIMPL-20583](../../README.md) (L0) › [SIMPL-24778](../README.md) (L1) › SIMPL-24780 (L2)
>
> **L2 Requirement** · PUBLISHED IN WEB SITE: **Yes** · Requirement Type: **Functional**

<!-- field: description -->
## Description

Simpl-Open shall support a Provider to automatically deactivate a deployment script when the related VM template is deactivated.

The deactivation of the deployment script is only allowed when there is no active resource description linked to the deployment script.

The related deployment script cannot be used anymore to create a new resource description or a new version of a resource description.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24778 - A Provider deactivates a VM template](../README.md) (L1 Requirement)

**Children**

- 🔗 [SIMPL-24426 - A Provider deactivates the deployment script related to a deactivated VM template](Epic-SIMPL-24426/README.md) (Epic)

