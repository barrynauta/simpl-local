<!--
key: SIMPL-18452
type: Story
summary: Download and view full details of all vocabulary versions in the UI
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
parents: [SIMPL-16581]
created: 2025-09-16
updated: 2026-12-01
-->

# SIMPL-18452 - Download and view full details of all vocabulary versions in the UI

> **Trace:** [BP02B · SIMPL-18786](../../../../README.md) (L0) › [SIMPL-15931](../../../README.md) (L1) › [SIMPL-16809](../../README.md) (L2) › [SIMPL-16581](../README.md) (Epic) › SIMPL-18452 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Governance Authority

**I want** to download and view the complete details of a selected vocabulary version in the UI

**so that** I can review details before creating a new version

**Acceptance Criteria**

**Given** I am authenticated as a Governance Authority with permission to manage vocabularies

**And** I am on the Vocabulary Management page

**When** I open a vocabulary and select a specific version for review

**Then** I can access that selected version

**Given** I have selected a vocabulary version

**When** I click download

**Then** the system provides a file containing the full details of the selected version

Figma Mockup: [Vocabulary Management UI Mockup](https://www.figma.com/design/plnwsG2ElO7oQQWCIne7CH/Vocabulary-management?node-id=0-1&p=f&t=PsrNysYGOtCdEfl1-0)

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-16581 - The Governance Authority retrieves details of a vocabulary via UI and API](../README.md) (Epic)

