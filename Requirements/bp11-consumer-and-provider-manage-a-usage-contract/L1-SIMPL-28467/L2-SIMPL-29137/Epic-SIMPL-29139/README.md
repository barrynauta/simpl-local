<!--
key: SIMPL-29139
type: Epic
summary: A Participant performs follow-up actions when a usage contract has expired
status: Defined
priority: Low
epic_name: A Participant performs follow-up actions when a usage contract has expired
requirement_type: [Functional]
parents: [SIMPL-29137]
created: 2026-06-25
updated: 2026-12-01
-->

# SIMPL-29139 - A Participant performs follow-up actions when a usage contract has expired

> **Trace:** [BP11 · SIMPL-27777](../../../README.md) (L0) › [SIMPL-28467](../../README.md) (L1) › [SIMPL-29137](../README.md) (L2) › SIMPL-29139 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Participant performs follow-up actions when a usage contract has expired**

<!-- field: description -->
## Description

**As a** Participant

**I want** to receive a notification and perform the expiration action (e.g. terminate the the usage contract) when the usage contract expires

**So that** I am informed about the expiration of the usage contract and take action in order not to have service disruption.

**Acceptance criteria**

**Given** an established usage contract

**When** Simpl-Open detects that the usage contract has expired

**Then** Simpl-Open performs the expiration action (e.g. terminate the the usage contract)

**And** I receive a notification to inform me about the expiration of the usage contract

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-29137 - A Participant performs the contract expiration actions](../README.md) (L2 Requirement)

