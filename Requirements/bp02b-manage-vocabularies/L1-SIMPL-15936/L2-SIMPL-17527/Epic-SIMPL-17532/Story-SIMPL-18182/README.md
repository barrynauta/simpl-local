<!--
key: SIMPL-18182
type: Story
summary: Validate vocabulary semantics via UI
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "No"
parents: [SIMPL-17532]
created: 2025-09-10
updated: 2026-12-01
-->

# SIMPL-18182 - Validate vocabulary semantics via UI

> **Trace:** [BP02B · SIMPL-18786](../../../../README.md) (L0) › [SIMPL-15936](../../../README.md) (L1) › [SIMPL-17527](../../README.md) (L2) › [SIMPL-17532](../README.md) (Epic) › SIMPL-18182 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **No**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Governance Authority,

**I want** Simpl-Open to perform semantic validation automatically when I submit a vocabulary or a new vocabulary version via the UI

**so that** I can ensure terms are unique, consistent, and logically coherent

**Acceptance Criteria**

**AC1 – Semantic validation triggered after syntax validation**

Given a vocabulary or vocabulary version has passed **syntax validation**

When the vocabulary version is submitted via the UI

Then Simpl-Open performs **semantic validation**

**AC2 – Successful semantic validation**

Given a vocabulary version is semantically valid

When Simpl-Open completes semantic validation

Then the validation result is **successful**

**AC3 – Semantic validation failure reporting**

Given a vocabulary version contains semantic issues

When Simpl-Open completes semantic validation

Then Simpl-Open provides a structured report detailing semantic errors

Figma Mockup: [Vocabulary Management UI Mockup](https://www.figma.com/design/plnwsG2ElO7oQQWCIne7CH/Vocabulary-management?node-id=0-1&p=f&t=PsrNysYGOtCdEfl1-0)

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-17532 - The Governance Authority validates the semantic correctness of vocabularies](../README.md) (Epic)

