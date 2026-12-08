<!--
key: SIMPL-18169
type: Story
summary: Create a new vocabulary via UI
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
parents: [SIMPL-16592]
created: 2025-09-10
updated: 2026-12-01
-->

# SIMPL-18169 - Create a new vocabulary via UI

> **Trace:** [BP02B · SIMPL-18786](../../../../README.md) (L0) › [SIMPL-15933](../../../README.md) (L1) › [SIMPL-16004](../../README.md) (L2) › [SIMPL-16592](../README.md) (Epic) › SIMPL-18169 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Governance Authority user,

**I want to** create a new vocabulary by entering metadata into the UI

**so that** I can register a new controlled vocabulary for use in the data space

##### **Acceptance Criteria****AC1 – Access to creation form and required fields**

Given I am authenticated and authorized as a Governance Authority user with vocabulary management permissions

When I navigate to the Vocabulary Management UI

And I click the “New Vocabulary +” button

Then I am presented with a vocabulary creation form

And the following required fields are available:

- Name
- Description
- File upload\
  And no field for version or change log is displayed

**AC2 – Validation of input data**

Given I am authenticated and authorized as a Governance Authority user with vocabulary management permissions

And I have completed the vocabulary creation form

When I submit the form

Then Simpl-Open validates that:

- All required fields are provided
- Field formats are correct
- The vocabulary name is unique
- The uploaded file format is supported\
  And if validation fails, I am informed with appropriate error messages in the UI

Figma Mockup: [Vocabulary Management UI Mockup](https://www.figma.com/design/plnwsG2ElO7oQQWCIne7CH/Vocabulary-management?node-id=0-1&p=f&t=PsrNysYGOtCdEfl1-0)

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-16592 - The Governance Authority creates a new vocabulary via UI or API](../README.md) (Epic)

