<!--
key: SIMPL-35937
type: Story
summary: A Participant sets the notice period of their usage contracts with a default
status: PBI Defined
priority: Low
parents: [SIMPL-29129]
created: 2026-10-28
updated: 2026-12-03
-->

# SIMPL-35937 - A Participant sets the notice period of their usage contracts with a default

> **Trace:** [BP11 · SIMPL-27777](../../../../README.md) (L0) › [SIMPL-28463](../../../README.md) (L1) › [SIMPL-29123](../../README.md) (L2) › [SIMPL-29129](../README.md) (Epic) › SIMPL-35937 (Story)
>
> **Story** · ⚪ **Planned**

<!-- field: description -->
## Description

**As a** Participant

**I want** to configure the notice period of my usage contracts

**so that** I can take action during the notice period of my usage contract in order not to have service disruption.

**Acceptance criteria**

**AC1 - Set the notice period in the contract manager**

**Given** a usage contract offer request from a Consumer

**and** the usage contract becomes active for the first time

**And** I have set the expiration date of the usage contract

**Then** I determine and store the date of the start of the notice period based on a default notice period

**and** I can observe the start date of the notice period in the contract manager UI for the established contract

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-29129 - A Participant configures the notice period of their usage contracts](../README.md) (Epic)

