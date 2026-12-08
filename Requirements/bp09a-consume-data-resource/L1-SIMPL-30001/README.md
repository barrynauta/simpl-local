<!--
key: SIMPL-30001
type: L1 Requirement
summary: A Provider verifies the consent status during a data resource consumption request
status: Defined
priority: Low
published: "Yes"
requirement_type: [Functional]
parents: [SIMPL-10772]
children: [SIMPL-30002, SIMPL-30004]
created: 2026-07-09
updated: 2026-12-01
-->

# SIMPL-30001 - A Provider verifies the consent status during a data resource consumption request

> **Trace:** [BP09A · SIMPL-10772](../README.md) (L0) › SIMPL-30001 (L1)
>
> **L1 Requirement** · PUBLISHED IN WEB SITE: **Yes** · Requirement Type: **Functional**

<!-- field: description -->
## Description

Simpl-Open shall support the Provider to automatically:

- Verify whether the status of the resource consent assertion linked to the resource description for which the data resource consumption is requested is active;
- Verify whether the status of the contract consent assertion linked to the usage contract for which the data resource consumption is requested is active.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-10772 - BP09A – Consumer consumes a data resource from a Provider](../README.md) (L0 Requirement)

**Children**

- 🔗 [SIMPL-30002 - A Provider verifies the resource consent status during a data consumption request](L2-SIMPL-30002/README.md) (L2 Requirement)
- 🔗 [SIMPL-30004 - A Provider verifies the contract consent status during a data consumption request](L2-SIMPL-30004/README.md) (L2 Requirement)

