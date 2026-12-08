<!--
key: SIMPL-18191
type: Story
summary: Automatic deprecation of previous vocabulary version UI
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
parents: [SIMPL-17435]
created: 2025-09-10
updated: 2026-12-01
-->

# SIMPL-18191 - Automatic deprecation of previous vocabulary version UI

> **Trace:** [BP02B · SIMPL-18786](../../../../README.md) (L0) › [SIMPL-15937](../../../README.md) (L1) › [SIMPL-17392](../../README.md) (L2) › [SIMPL-17435](../README.md) (Epic) › SIMPL-18191 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Governance Authority user,

**I want to** automatically deprecate previous vocabulary versions when I create a new version,

**so that** outdated vocabularies are no longer actively used but remain referenceable for backward compatibility.

##### **Acceptance Criteria****AC1 – Automatic deprecation and activation**

Given I am an authenticated Governance Authority user with permissions to manage vocabularies

And I create a new version of an existing vocabulary

When the new version is successfully created

Then the system sets the newly created version status to ACTIVE

And the system sets all previous versions of that vocabulary to DEPRECATED

Figma Mockup: [Vocabulary Management UI Mockup](https://www.figma.com/design/plnwsG2ElO7oQQWCIne7CH/Vocabulary-management?node-id=0-1&p=f&t=PsrNysYGOtCdEfl1-0)

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-17435 - The Governance Authority deprecates previous versions of vocabularies](../README.md) (Epic)

