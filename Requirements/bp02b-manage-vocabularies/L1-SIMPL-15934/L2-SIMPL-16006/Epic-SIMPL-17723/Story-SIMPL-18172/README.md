<!--
key: SIMPL-18172
type: Story
summary: Create a new version of a vocabulary via UI
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
parents: [SIMPL-17723]
created: 2025-09-10
updated: 2026-12-01
-->

# SIMPL-18172 - Create a new version of a vocabulary via UI

> **Trace:** [BP02B · SIMPL-18786](../../../../README.md) (L0) › [SIMPL-15934](../../../README.md) (L1) › [SIMPL-16006](../../README.md) (L2) › [SIMPL-17723](../README.md) (Epic) › SIMPL-18172 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Governance Authority user,

**I want to** create a new version of an existing vocabulary via the UI

**so that** I can maintain and adapt vocabulary content according to evolving requirements

##### **Acceptance Criteria****AC1 – Open update form with pre-filled data**

Given I am authenticated as a Governance Authority user with vocabulary management permissions

And I am viewing an existing vocabulary management page

When I click the three dots menu

And I click the "Update" button

Then I am presented with a form pre-filled with the existing vocabulary metadata and content

**AC2 – Successfully create a new vocabulary version**

Given I am editing the vocabulary update form

When I update the metadata and/or vocabulary content, including providing a change summary and uploading an updated file

And I submit the form with all validations passing

Then Simpl-Open creates a new vocabulary version linked to the previous versions

And the new version is automatically marked as ACTIVE

And all previous versions are automatically marked as DEPRECATED

And a notification is displayed confirming that the new version was successfully created

**AC3 – Handle unexpected system error during version creation (negative scenario)**

Given I have submitted the vocabulary update form

When an unexpected error occurs during the creation of the new version

Then Simpl-Open does not create a new version

And I am presented with an error notification indicating that the operation failed

And I am advised to retry or contact support

Figma Mockup: [Vocabulary Management UI Mockup](https://www.figma.com/design/plnwsG2ElO7oQQWCIne7CH/Vocabulary-management?node-id=0-1&p=f&t=PsrNysYGOtCdEfl1-0)

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-17723 - The Governance Authority creates a new version of a vocabulary via UI and API](../README.md) (Epic)

