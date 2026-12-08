<!--
key: SIMPL-24776
type: L2 Requirement
summary: A Provider updates a VM template
status: Defined
priority: Low
published: "Yes"
requirement_type: [Functional]
parents: [SIMPL-24707]
children: [SIMPL-24423]
created: 2026-03-04
updated: 2026-12-01
-->

# SIMPL-24776 - A Provider updates a VM template

> **Trace:** [SA04 · SIMPL-20583](../../README.md) (L0) › [SIMPL-24707](../README.md) (L1) › SIMPL-24776 (L2)
>
> **L2 Requirement** · PUBLISHED IN WEB SITE: **Yes** · Requirement Type: **Functional**

<!-- field: description -->
## Description

Simpl-Open shall allow a Provider to update a previously created VM template via UI and API by defining following information:

- General properties.
- Providing cloud environment configurations.
- VM configurations (cloud-init).
- Operating system.
- Hardware configuration (CPU cores, RAM, storage).
- Post provisioning configurations.
- VM policies.

If the related deployment script is linked to a resource description, a new VM template is created. If the related deployment script is not linked to a resource description, the existing VM template is updated directly.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24707 - A Provider updates a VM template](../README.md) (L1 Requirement)

**Children**

- 🔗 [SIMPL-24423 - A Provider updates a VM template](Epic-SIMPL-24423/README.md) (Epic)

