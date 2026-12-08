<!--
key: SIMPL-1185
type: Story
summary: Define Script Storage Management Module Architecture
status: DevTeam PBI is ready for Implementation check
priority: Critical
release: [Minor Release Q3-2024]
parents: [SIMPL-570]
created: 2024-06-28
updated: 2026-12-01
-->

# SIMPL-1185 - Define Script Storage Management Module Architecture

> **Trace:** [SA04 · SIMPL-20583](../../../../README.md) (L0) › [SIMPL-20594](../../../README.md) (L1) › [SIMPL-20595](../../README.md) (L2) › [SIMPL-570](../README.md) (Epic) › SIMPL-1185 (Story)
>
> **Story** · 🟢 **Developed**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

Following the existing higher level architecture of triggering module, Define the architecture of the mechanisms that:

-

- Stores the deployment script (and its hash, and a unique ID assigned to it) in Database
- Stores the deployment script in Storage / Repository
- Invalidates (or removes, based on business requirement) the deployment script in database (based on the unique ID)
- Removes the deployment script from repository or storage
- Provides relevant infrastructure specific parameter related to the deployment script, to be added to the infrastructure offering (SD) on the catalogue (see SIMPL-706)

AC: Architectural diagrams and definitions are be provided in details and clarity to be used for the development of the script storage management module, as part of the triggering module.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-570 - A Provider uploads a new deployment script](../README.md) (Epic)

