<!--
key: SIMPL-10013
type: Story
summary: Manual decommissioning to rely on resource ID
status: DevTeam PBI is ready for Implementation check
priority: Medium
to_integrate: "No"
release: [Minor Release Q1-2025]
parents: [SIMPL-2112]
created: 2025-01-27
updated: 2026-12-01
-->

# SIMPL-10013 - Manual decommissioning to rely on resource ID

> **Trace:** [BP08 · SIMPL-10771](../../../../README.md) (L0) › [SIMPL-1384](../../../README.md) (L1) › [SIMPL-1630](../../README.md) (L2) › [SIMPL-2112](../README.md) (Epic) › SIMPL-10013 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **No**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

As an Infrastructure Provider, I want to be able to decommission each individual provisioned resource by its resource ID so that I have precise control over provisioning compared to decommissioning by deployment script ID.

**AC:** Given that the resource ID now exists, when the Infrastructure Provisioner decommissions by that Resource ID then the provisioned resource should be decommissioned, without decommissioning any resources created with that same Deployment Script ID.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2112 - Allow Service Decommissioning](../README.md) (Epic)

