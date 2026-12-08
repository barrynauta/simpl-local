<!--
key: SIMPL-18176
type: Story
summary: Access deprecated vocabulary versions in UI
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
parents: [SIMPL-17768]
created: 2025-09-10
updated: 2026-12-01
-->

# SIMPL-18176 - Access deprecated vocabulary versions in UI

> **Trace:** [BP02B · SIMPL-18786](../../../../README.md) (L0) › [SIMPL-15935](../../../README.md) (L1) › [SIMPL-16009](../../README.md) (L2) › [SIMPL-17768](../README.md) (Epic) › SIMPL-18176 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Governance Authority,

**I want to** access deprecated vocabulary versions in the UI

**so that** I can review or audit historical versions and understand how they affect current resources

**Acceptance Criteria**

**AC1 – Authentication and authorization**

Given I am an authenticated Governance Authority user

And I have a role authorizing read access to the vocabulary history

When I access the vocabulary management or history interface

Then I am authorized to view vocabulary versions, including deprecated ones

**AC2 – Display deprecated versions**

Given there are vocabulary versions marked as **DEPRECATED**

When I search, filter, or browse vocabulary versions

Then the system displays the deprecated versions

And each deprecated version is clearly labeled as **DEPRECATED**

**AC3 – View metadata of deprecated versions**

Given a deprecated vocabulary version is displayed

When I select or open that version

Then I can view all associated metadata (e.g., version identifier, creation date, creator, change summary)

Figma Mockup: [Vocabulary Management UI Mockup](https://www.figma.com/design/plnwsG2ElO7oQQWCIne7CH/Vocabulary-management?node-id=0-1&p=f&t=PsrNysYGOtCdEfl1-0)

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-17768 - The Governance Authority retains deprecated vocabularies for referencing](../README.md) (Epic)

