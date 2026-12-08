<!--
key: SIMPL-24777
type: L2 Requirement
summary: A Provider updates the deployment script based on an update of the VM template
status: Defined
priority: Low
published: "Yes"
requirement_type: [Functional]
parents: [SIMPL-24707]
children: [SIMPL-24424]
created: 2026-03-04
updated: 2026-12-01
-->

# SIMPL-24777 - A Provider updates the deployment script based on an update of the VM template

> **Trace:** [SA04 · SIMPL-20583](../../README.md) (L0) › [SIMPL-24707](../README.md) (L1) › SIMPL-24777 (L2)
>
> **L2 Requirement** · PUBLISHED IN WEB SITE: **Yes** · Requirement Type: **Functional**

<!-- field: description -->
## Description

Simpl-Open shall support a Provider to automatically update the deployment script when the related VM template is updated.

If the deployment script is linked to a resource description, a new deployment script is created. If there is no linked resource description, the existing deployment scripted is updated directly.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24707 - A Provider updates a VM template](../README.md) (L1 Requirement)

**Children**

- 🔗 [SIMPL-24424 - A Provider updates the deployment script based on an update of the VM template](Epic-SIMPL-24424/README.md) (Epic)

