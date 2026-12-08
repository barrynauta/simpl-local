<!--
key: SIMPL-18174
type: Story
summary: Update vocabulary status via UI
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
parents: [SIMPL-16631]
created: 2025-09-10
updated: 2026-12-01
-->

# SIMPL-18174 - Update vocabulary status via UI

> **Trace:** [BP02B · SIMPL-18786](../../../../README.md) (L0) › [SIMPL-15935](../../../README.md) (L1) › [SIMPL-16009](../../README.md) (L2) › [SIMPL-16631](../README.md) (Epic) › SIMPL-18174 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Governance Authority

**I want** to update a vocabulary status via the UI

**so that** I can manually mark a vocabulary as `DEPRECATED` or restore it to `ACTIVE`

**Acceptance Criteria**

**Given** I am authenticated and authorised as a Governance Authority

**And** I am viewing a vocabulary management page

**When** I select the status-change action for a vocabulary

**And** I choose `ACTIVE` or `DEPRECATED`

**Then** the system updates the vocabulary status accordingly

**And** shows the updated status in the UI

**And** displays a notification confirming the vocabulary status was successfully updated

**Negative Scenario - Selected vocabulary is no longer available**

**Given** I am authenticated and authorised as a Governance Authority

**And** I am viewing a vocabulary management page

**When** I select the status-change action for a vocabulary that is no longer available

**Then** the system informs me that the vocabulary could not be found

**And** no status change is applied

**Negative Scenario - Error occurs while updating the vocabulary status**

**Given** I am authenticated and authorised as a Governance Authority

**And** I am viewing a vocabulary management page

**When** I select the status-change action for a vocabulary and the update fails during processing

**Then** the system informs me that the vocabulary status could not be updated

**And** the vocabulary status remains unchanged in the UI

Figma Mockup: [Vocabulary Management UI Mockup](https://www.figma.com/design/plnwsG2ElO7oQQWCIne7CH/Vocabulary-management?node-id=0-1&p=f&t=PsrNysYGOtCdEfl1-0)

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-16631 - The Governance Authority deprecates a vocabulary via UI and API](../README.md) (Epic)

