<!--
key: SIMPL-18163
type: Story
summary: Sort and filter vocabulary list via UI
status: Ready for DG Acceptance
priority: Low
to_integrate: "No"
parents: [SIMPL-16591]
created: 2025-09-10
updated: 2026-12-01
-->

# SIMPL-18163 - Sort and filter vocabulary list via UI

> **Trace:** [BP02B · SIMPL-18786](../../../../README.md) (L0) › [SIMPL-15931](../../../README.md) (L1) › [SIMPL-16001](../../README.md) (L2) › [SIMPL-16591](../README.md) (Epic) › SIMPL-18163 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **No**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Governance Authority

**I want** to filter and sort the vocabulary list in the UI

**so that** I can quickly find vocabularies based on status, name, or creation date

**Acceptance Criteria**

**Given** I am authenticated as a Governance Authority and viewing the vocabulary list

**When** I apply a filter (e.g., "Vocabulary Status = Deprecated" or "Name contains 'shacl'")\*`*`

**Then** the list updates to show only vocabularies that match the filter

**Given** I click on a sortable column header

**When** the list is reloaded

**Then** vocabularies are ordered according to that column in ascending or descending order

Figma Mockup: [Vocabulary Management UI Mockup](https://www.figma.com/design/plnwsG2ElO7oQQWCIne7CH/Vocabulary-management?node-id=0-1&p=f&t=PsrNysYGOtCdEfl1-0)

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-16591 - The Governance Authority consults an overview of vocabularies via the UI and API](../README.md) (Epic)

