<!--
key: SIMPL-232
type: Story
summary: "[UI] Displaying Self-description Fields in the UI - SD Tool"
status: DevTeam PBI is ready for Implementation check
priority: Low
release: [Minor Release Q3-2024]
parents: [SIMPL-15863]
created: 2024-04-26
updated: 2026-12-01
-->

# SIMPL-232 - [UI] Displaying Self-description Fields in the UI - SD Tool

> **Trace:** [BP05B · SIMPL-10768](../../../../README.md) (L0) › [SIMPL-14688](../../../README.md) (L1) › [SIMPL-14731](../../README.md) (L2) › [SIMPL-15863](../README.md) (Epic) › SIMPL-232 (Story)
>
> **Story** · 🟢 **Developed**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** service provider **I want** to see the fields I need to specify for the self-description **so that** I can understand the mandatory and optional structure required for self-descriptions

**Linked Sovereign X US ID:** TAE_US_027, TAE_US_029

**Technical Specification:**

The UI Frontend for the SD-Tool should show the required fields for the self-description of the Service and if they are mandatory or have constraints. Which fields and their properties should be defined by a schema in YAML that can change and automatically leads to different UI.

**UI-Wireframe:**

mock up docu

*\[image: mockup_sd.png\]*

**Acceptance Criteria:**

1. **A service provider can see the fields in the UI.**
2. **A service provider can see if a field is mandatory or not.**
3. **A service provider can see if a field has constraints.**
4. **Three different types of Service Offerings (APP, Data and Infra)**
5. **The UI is changed if the YAML Configuration of the schema changes.**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-15863 - A Provider adds common metadata to a new Resource description via UI](../README.md) (Epic)

