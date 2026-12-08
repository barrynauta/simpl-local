<!--
key: SIMPL-18193
type: Story
summary: Receive vocabulary validation report via UI
status: Ready for DG Acceptance
priority: Low
to_integrate: "No"
parents: [SIMPL-16628]
created: 2025-09-10
updated: 2026-12-01
-->

# SIMPL-18193 - Receive vocabulary validation report via UI

> **Trace:** [BP02B · SIMPL-18786](../../../../README.md) (L0) › [SIMPL-15936](../../../README.md) (L1) › [SIMPL-16016](../../README.md) (L2) › [SIMPL-16628](../README.md) (Epic) › SIMPL-18193 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **No**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Governance Authority,

**I want to** receive a detailed validation report while submitting a vocabulary via the UI,

**so that** I can review and correct any syntax or semantic errors before completing vocabulary creation or version update.

**Acceptance Criteria**

**Positive Scenario - Submitted vocabulary passes validation**

**Given** I am authenticated as a Governance Authority user

**And** I upload or submit a vocabulary in the UI as part of vocabulary creation or version update

**When** the submitted vocabulary passes validation

**Then** the UI confirms successful validation

**And** I can complete the flow without validation errors

**Negative Scenario - Submitted vocabulary contains validation errors**

**Given** I am authenticated as a Governance Authority user

**And** I upload or submit a vocabulary in the UI as part of vocabulary creation or version update

**When** the submitted vocabulary contains validation errors

**Then** the UI displays a detailed structured report highlighting the errors, including their nature and location

**And** I cannot complete the flow until the blocking validation errors are resolved

Figma Mockup: [Vocabulary Management UI Mockup](https://www.figma.com/design/plnwsG2ElO7oQQWCIne7CH/Vocabulary-management?node-id=0-1&p=f&t=PsrNysYGOtCdEfl1-0)

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-16628 - The Governance Authority receives a vocabulary validation report](../README.md) (Epic)

