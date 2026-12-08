<!--
key: SIMPL-233
type: Story
summary: Interactively Create a Service Self-Description
status: Ready for DG Acceptance
priority: Low
release: [Minor Release Q3-2024]
parents: [SIMPL-2292]
created: 2024-04-26
updated: 2026-12-01
-->

# SIMPL-233 - Interactively Create a Service Self-Description

> **Trace:** [BP05B · SIMPL-10768](../../../../README.md) (L0) › [SIMPL-14729](../../../README.md) (L1) › [SIMPL-14745](../../README.md) (L2) › [SIMPL-2292](../README.md) (Epic) › SIMPL-233 (Story)
>
> **Story** · 🟢 **Developed**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** service provider **I want** interactively fill a self-description for my dataset in the UI **so that** I can ensuring compliance with the required structure and metadata.

**Linked Sovereign X US ID:** TAE_US_029, TAE_US_032, TAE_US_033

**Technical Specification:**

The UI Frontend for the SD-Tool should support the user in specifying the self-description. Depending on the allowed data type the SD-Tool should support appropriate input methods, for instance a date picker for a date attribute.

**Acceptance Criteria:**

1. **A service provider can only input numbers if the field is numerical.**
2. -**A service provider can use a date picker for fields that contain date information.**-
3. **Supports DATA, -APP, Infrastructure-**
4. -**A service provider is provided feedback if he reaches the maximum length for a text field.**-
5. **It is possible to use tab to jump to the next input field.**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2292 - A Provider signs and submits a new Resource description or a new version of a Resource description](../README.md) (Epic)

