<!--
key: SIMPL-1182
type: Story
summary: Research Spike - Add/Remove Deployment Script
status: DevTeam PBI is ready for Implementation check
priority: Medium
release: [Minor Release Q3-2024]
parents: [SIMPL-570]
created: 2024-06-28
updated: 2026-12-01
-->

# SIMPL-1182 - Research Spike - Add/Remove Deployment Script

> **Trace:** [SA04 · SIMPL-20583](../../../../README.md) (L0) › [SIMPL-20594](../../../README.md) (L1) › [SIMPL-20595](../../README.md) (L2) › [SIMPL-570](../README.md) (Epic) › SIMPL-1182 (Story)
>
> **Story** · 🟢 **Developed**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

As a parent ticket for SIMPL-591, SIMPL-592 and SIMPL-1220, this ticket is covering adding and removing of the deployment script to/from the deployment script data store.

Information from SIMPL-1185 and SIMPL-704 must be considered.

When an infra offering (SD) is being added to the catalogue (covered by TSI), a deployment script must be linked to that offering (added to the storage), and when the same offering is being removed, the linked deployment script must also be removed (depending on removal criteria).

**AC**: The results and findings of ticket must be directly usable by the development team to be able to develop the part of the code that is going to handle "adding" and "removing" of the deployment script", to/from the "deployment script data store"

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-570 - A Provider uploads a new deployment script](../README.md) (Epic)

