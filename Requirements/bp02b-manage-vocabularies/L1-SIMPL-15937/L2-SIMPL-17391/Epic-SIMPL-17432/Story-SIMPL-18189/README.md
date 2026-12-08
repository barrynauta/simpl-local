<!--
key: SIMPL-18189
type: Story
summary: Automatic versioning of vocabularies via UI
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
parents: [SIMPL-17432]
created: 2025-09-10
updated: 2026-12-01
-->

# SIMPL-18189 - Automatic versioning of vocabularies via UI

> **Trace:** [BP02B · SIMPL-18786](../../../../README.md) (L0) › [SIMPL-15937](../../../README.md) (L1) › [SIMPL-17391](../../README.md) (L2) › [SIMPL-17432](../README.md) (Epic) › SIMPL-18189 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Governance Authority user,

**I want to** have the UI automatically assign the next version identifier when I create a new version of an existing vocabulary,

**so that** version numbering remains consistent and traceable without manual input.

##### **Acceptance Criteria****AC1 – Automatic version assignment on successful creation**

Given I am authenticated as a Governance Authority user with vocabulary management rights

And I am accessing an existing vocabulary in the UI

When I initiate the creation of a new version

And I submit the new vocabulary version

Then Simpl-Open automatically generates and assigns the next version identifier based on the versioning algorithm

And Simpl-Open stores this version together with the vocabulary

**AC2 – No manual input required for versioning**

Given I am creating a new version of a vocabulary

When I fill in and submit the form

Then I am not required to enter or modify the version identifier manually

**AC3 – UI feedback on assigned version**

Given a new version has been successfully created

When the operation completes

Then the UI displays a confirmation message including the newly assigned version identifier

Figma Mockup: [Vocabulary Management UI Mockup](https://www.figma.com/design/plnwsG2ElO7oQQWCIne7CH/Vocabulary-management?node-id=0-1&p=f&t=PsrNysYGOtCdEfl1-0)

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-17432 - The Governance Authority assigns a version to a vocabulary during publication](../README.md) (Epic)

