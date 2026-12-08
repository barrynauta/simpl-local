<!--
key: SIMPL-5297
type: Story
summary: Store Usage Contract
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-16208]
created: 2024-09-25
updated: 2026-12-01
-->

# SIMPL-5297 - Store Usage Contract

> **Trace:** [BP07 · SIMPL-10770](../../../../README.md) (L0) › [SIMPL-16718](../../../README.md) (L1) › [SIMPL-16717](../../README.md) (L2) › [SIMPL-16208](../README.md) (Epic) › SIMPL-5297 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

Provider / Consumer

**I want to**

To store the signed usage contract in machine readable format, as well as human readable format

**So that**

I can refer to the stored usage contract for resource consumption, billing, and other legitimate purposes

**Acceptance Criteria:**

- Signed contract stored and accessible for future reference in a relational database
- The signed usage contract is stored in both human and machine readable formats. The machine readable object will be stored in table fields, and the human readable format will be a PDF stored as an object within the table

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-16208 - Provider stores signed usage contract](../README.md) (Epic)

