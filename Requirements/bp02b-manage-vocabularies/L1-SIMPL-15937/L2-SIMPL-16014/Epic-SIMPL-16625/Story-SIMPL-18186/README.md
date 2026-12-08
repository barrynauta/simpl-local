<!--
key: SIMPL-18186
type: Story
summary: Automatic publication of vocabularies UI
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
parents: [SIMPL-16625]
created: 2025-09-10
updated: 2026-12-01
-->

# SIMPL-18186 - Automatic publication of vocabularies UI

> **Trace:** [BP02B · SIMPL-18786](../../../../README.md) (L0) › [SIMPL-15937](../../../README.md) (L1) › [SIMPL-16014](../../README.md) (L2) › [SIMPL-16625](../README.md) (Epic) › SIMPL-18186 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Governance Authority user,

**I want to** have a new vocabulary or vocabulary version automatically become available after successful validation

**so that** I do not require a manual publication action

##### **Acceptance Criteria****AC1 - Automatic publication after successful validation**

Given a newly submitted vocabulary or vocabulary version has passed all required validations

When the vocabulary is stored in the system

Then the system automatically sets its status to ACTIVE

Figma Mockup: [Vocabulary Management UI Mockup](https://www.figma.com/design/plnwsG2ElO7oQQWCIne7CH/Vocabulary-management?node-id=0-1&p=f&t=PsrNysYGOtCdEfl1-0)

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-16625 - The Governance Authority publishes a validated vocabulary](../README.md) (Epic)

