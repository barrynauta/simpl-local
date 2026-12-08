<!--
key: SIMPL-18167
type: Story
summary: View version history of a vocabulary in the UI
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
parents: [SIMPL-16584]
created: 2025-09-10
updated: 2026-12-01
-->

# SIMPL-18167 - View version history of a vocabulary in the UI

> **Trace:** [BP02B · SIMPL-18786](../../../../README.md) (L0) › [SIMPL-15931](../../../README.md) (L1) › [SIMPL-16810](../../README.md) (L2) › [SIMPL-16584](../README.md) (Epic) › SIMPL-18167 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Governance Authority

**I want** to view the version history of a selected vocabulary in the UI

**so that** I can understand how it has evolved over time

**Acceptance Criteria**

**Given** I am authenticated as a Governance Authority

**And** I have navigated to a vocabulary management page in the UI

**When** I open the history of a selected vocabulary

**Then** I am redirected to the vocabulary details page

**And** I see a chronological list of all versions of the vocabulary including:

- Name (in the header)
- Actions (Download)
- Version (Version number)
- Status (Active, Deprecated)
- Date created
- Description
- Change log

Figma Mockup: [Vocabulary Management UI Mockup](https://www.figma.com/design/plnwsG2ElO7oQQWCIne7CH/Vocabulary-management?node-id=0-1&p=f&t=PsrNysYGOtCdEfl1-0)

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-16584 - The Governance Authority consults the version history of a vocabulary via UI and API](../README.md) (Epic)

