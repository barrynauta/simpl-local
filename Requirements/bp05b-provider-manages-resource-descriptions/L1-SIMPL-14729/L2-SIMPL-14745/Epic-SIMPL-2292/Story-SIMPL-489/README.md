<!--
key: SIMPL-489
type: Story
summary: Syntax Validation of Self-Description
status: Ready for DG Acceptance
priority: Low
release: [Minor Release Q3-2024]
parents: [SIMPL-2292]
created: 2024-05-28
updated: 2026-12-01
-->

# SIMPL-489 - Syntax Validation of Self-Description

> **Trace:** [BP05B · SIMPL-10768](../../../../README.md) (L0) › [SIMPL-14729](../../../README.md) (L1) › [SIMPL-14745](../../README.md) (L2) › [SIMPL-2292](../README.md) (Epic) › SIMPL-489 (Story)
>
> **Story** · 🟢 **Developed**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

As a Provider Agent

I want validate the syntax of the self-description

So that to ensure the self-description adheres to the rules and structure defined by the JSON and JSON-LD specifications

AC

1. If any syntax errors are found, review the error messages provided by the validation engine to understand the issue
2. Check if correct syntax passes or incorrect syntax fails validation
3. Verify if the missing mandatory fields cause validation failure
4. Check if input with incorect data type cause validation failure
5. Check if alphabets in number fields where only numbers are allowed

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2292 - A Provider signs and submits a new Resource description or a new version of a Resource description](../README.md) (Epic)

