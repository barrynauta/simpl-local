<!--
key: SIMPL-18559
type: Story
summary: Warning on deprecated vocabulary versions in Vocabulary History UI
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "No"
parents: [SIMPL-17812]
created: 2025-09-19
updated: 2026-12-01
-->

# SIMPL-18559 - Warning on deprecated vocabulary versions in Vocabulary History UI

> **Trace:** [BP02B · SIMPL-18786](../../../../README.md) (L0) › [SIMPL-15935](../../../README.md) (L1) › [SIMPL-16009](../../README.md) (L2) › [SIMPL-17812](../README.md) (Epic) › SIMPL-18559 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **No**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Governance Authority user,

**I want to** see a warning when deprecated vocabulary versions are shown on the vocabulary history page

**so that** I am discouraged from using them in future resources

##### **Acceptance Criteria****AC1 – Warning and redirection to active version**

Given I am an authenticated Governance Authority user with any role

And a vocabulary version has status DEPRECATED

And there is a more recent ACTIVE version for this vocabulary

When I view it on the vocabulary history page

Then Simpl-Open displays a clear warning message indicating that the version is deprecated

And Simpl-Open provides a visible reference to the latest ACTIVE version

**AC2 – Warning displayed when no active version exists**

Given I am an authenticated Governance Authority user with any role

And a vocabulary version has status DEPRECATED

And there is no ACTIVE version available for this vocabulary

When I view it on the vocabulary history page

Then Simpl-Open displays a clear warning message indicating that the version is deprecated

Figma Mockup: [Vocabulary Management UI Mockup](https://www.figma.com/design/plnwsG2ElO7oQQWCIne7CH/Vocabulary-management?node-id=0-1&p=f&t=PsrNysYGOtCdEfl1-0)

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-17812 - The Governance Authority discourages use of deprecated vocabularies](../README.md) (Epic)

