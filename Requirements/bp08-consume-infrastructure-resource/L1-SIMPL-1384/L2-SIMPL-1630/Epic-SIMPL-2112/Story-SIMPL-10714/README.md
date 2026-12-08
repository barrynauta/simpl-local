<!--
key: SIMPL-10714
type: Story
summary: Decommissioning based on a unique identifier
status: DevTeam PBI is ready for Implementation check
priority: Medium
impact_on: Business
to_integrate: "Yes"
release: [Major Release Q2-2025]
parents: [SIMPL-2112]
created: 2025-02-24
updated: 2026-12-01
-->

# SIMPL-10714 - Decommissioning based on a unique identifier

> **Trace:** [BP08 · SIMPL-10771](../../../../README.md) (L0) › [SIMPL-1384](../../../README.md) (L1) › [SIMPL-1630](../../README.md) (L2) › [SIMPL-2112](../README.md) (Epic) › SIMPL-10714 (Story)
>
> **Story** · 🟢 **Developed** · Impact on: **Business** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

As an Infrastructure Provider, I want to provide the technical possibility of decommissioning multiple infrastructure resources that are linked to a unique identifier other than the deployment script ID , so that infrastructure consumers can decommission all infrastructure resources that are linked to a contract all at once.

AC: Decommissioning terminates all resources associated with the provided unique identifier which is received at the time of contracting, replacing the DeploymentScriptID and ResourceID as the identifier for decommissioning.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2112 - Allow Service Decommissioning](../README.md) (Epic)

