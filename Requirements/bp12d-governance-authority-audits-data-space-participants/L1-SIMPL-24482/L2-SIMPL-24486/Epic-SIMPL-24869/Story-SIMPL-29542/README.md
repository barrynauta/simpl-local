<!--
key: SIMPL-29542
type: Story
summary: The Governance Authority stores a generated audit alert
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "No"
components: [Onboarding]
parents: [SIMPL-24869]
created: 2026-07-02
updated: 2026-12-01
-->

# SIMPL-29542 - The Governance Authority stores a generated audit alert

> **Trace:** [BP12D · SIMPL-10779](../../../../README.md) (L0) › [SIMPL-24482](../../../README.md) (L1) › [SIMPL-24486](../../README.md) (L2) › [SIMPL-24869](../README.md) (Epic) › SIMPL-29542 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **No**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Governance Authority,

**I want to** retain generated audit alerts in the alert repository,

**So that** their details remain available for subsequent investigation.

##### Acceptance Criteria

**AC1 — Persist an alert**

**When** an audit alert is generated

**Then** its identifier, timestamp, alert-rule reference, and triggering audit context are persisted.

**AC2 — Retrieve a stored alert**

**Given** an audit alert has been persisted

**When** the repository is queried by its identifier

**Then** the stored alert and its associated context are returned.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24869 - The Governance Authority stores audit alerts](../README.md) (Epic)

