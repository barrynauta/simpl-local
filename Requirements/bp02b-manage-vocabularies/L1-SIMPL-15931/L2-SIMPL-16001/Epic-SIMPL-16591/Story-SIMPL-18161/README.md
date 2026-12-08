<!--
key: SIMPL-18161
type: Story
summary: View All vocabularies and their definitions via UI
status: Ready for DG Acceptance
priority: Low
to_integrate: "No"
parents: [SIMPL-16591]
created: 2025-09-10
updated: 2026-12-01
-->

# SIMPL-18161 - View All vocabularies and their definitions via UI

> **Trace:** [BP02B · SIMPL-18786](../../../../README.md) (L0) › [SIMPL-15931](../../../README.md) (L1) › [SIMPL-16001](../../README.md) (L2) › [SIMPL-16591](../README.md) (Epic) › SIMPL-18161 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **No**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Governance Authority

**I want** to view a list of all vocabularies and their current versions in the UI

**so that** I can review them and check their current status and other related data

**Acceptance Criteria**

**Positive Scenario**

**Given** I am authenticated as a Governance Authority with a role authorizing vocabulary management

**When** I navigate to the Vocabulary Management screen in the UI

**Then** I see a list of all vocabularies, with each row showing: an expandable three-dot menu named actions, vocabulary name, description, current version, vocabulary status (\`Active\`, \`Deprecated\`), date created, last updated, and creator

**Negative Scenario**

**Given** I am authenticated as a Governance Authority with a role authorizing vocabulary management

**When** an error occurs while Simpl-Open processes my request to retrieve vocabularies in the UI

**Then** I am informed that the vocabulary list could not be loaded

**And** the UI displays the details about the error that occurred

**Notes:**

- This story covers listing vocabularies in the Vocabulary Management UI.
- The minimum actions shown in the row-level three-dot menu are *View vocabulary details* and *Download vocabulary*. (these are not functional until their respective functionality is implemented SIMPL-18452)
- The detailed behaviour of each action is covered in separate user stories.

Figma Mockup: [Vocabulary Management UI Mockup](https://www.figma.com/design/plnwsG2ElO7oQQWCIne7CH/Vocabulary-management?node-id=0-1&p=f&t=PsrNysYGOtCdEfl1-0)

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-16591 - The Governance Authority consults an overview of vocabularies via the UI and API](../README.md) (Epic)

