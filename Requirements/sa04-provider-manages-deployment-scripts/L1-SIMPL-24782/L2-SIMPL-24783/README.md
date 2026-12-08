<!--
key: SIMPL-24783
type: L2 Requirement
summary: A Provider updates a selected deployment script
status: In Progress
priority: Low
published: "Yes"
requirement_type: [Functional]
parents: [SIMPL-24782]
children: [SIMPL-24428, SIMPL-27041, SIMPL-27042]
created: 2026-03-04
updated: 2026-12-01
-->

# SIMPL-24783 - A Provider updates a selected deployment script

> **Trace:** [SA04 · SIMPL-20583](../../README.md) (L0) › [SIMPL-24782](../README.md) (L1) › SIMPL-24783 (L2)
>
> **L2 Requirement** · PUBLISHED IN WEB SITE: **Yes** · Requirement Type: **Functional**

<!-- field: description -->
## Description

Simpl-Open shall allow a Provider to update following information of a previously created deployment script via UI and API:

- Uploading a new deployment script;
- Selecting an output template and linking it to the deployment script.

If the deployment script is linked to a resource description, a new deployment script is created. If there is no linked resource description, the existing deployment scripted is updated directly.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24782 - A Provider updates a deployment script](../README.md) (L1 Requirement)

**Children**

- 🔗 [SIMPL-24428 - A Provider updates a selected deployment script](Epic-SIMPL-24428/README.md) (Epic)
- 🔗 [SIMPL-27041 - A Provider updates a selected deployment script for a VM \[Improvement\]](Epic-SIMPL-27041/README.md) (Epic)
- 🔗 [SIMPL-27042 - A Provider updates a selected deployment script for a cloud resource](Epic-SIMPL-27042/README.md) (Epic)

