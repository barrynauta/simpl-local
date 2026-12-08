<!--
key: SIMPL-21646
type: Story
summary: "[UI] A provider consults the version history of a resource description"
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
parents: [SIMPL-13658]
created: 2025-12-02
updated: 2026-12-01
-->

# SIMPL-21646 - [UI] A provider consults the version history of a resource description

> **Trace:** [BP05B · SIMPL-10768](../../../../README.md) (L0) › [SIMPL-12897](../../../README.md) (L1) › [SIMPL-12904](../../README.md) (L2) › [SIMPL-13658](../README.md) (Epic) › SIMPL-21646 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

### Storycard

| | |
| --- | --- |
| As a | Provider |
| I want | to retrieve the version history of one of my own resource descriptions via UI |
| so that | I can review it and decide if any action should be taken. |

### Technical Details

From a technical perspective, the **sd‑tooling‑ui** component will invoke an API exposed by the **sd‑tooling‑be** component (defined through ticket **SIMPL‑21645** and implemented through ticket {\*}SIMPL-21647\*).

From a UI perspective, the following implementation is envisaged:

- The user accesses a summary page showing the resource descriptions created by the provider user. This summary displays only the latest version of each resource description.
- For each item in the list of resource descriptions, a button will be available that allows the user to navigate to a new view containing the list of resource descriptions representing previous versions of the current one. By clicking on one of these entries, the user will be able to view its details.\
  h1. Acceptance criteria

| Scenario | A Provider consults the version history of one of its own resource descriptions via UI |
| --- | --- |
| Given | I am authenticated as Provider |
| and | I have a role authorising the management of resource descriptions |
| when | I request to view the version history of one of my own resource descriptions  |
| then |  the version history of this resource description is displayed. |

| Scenario | Error while retrieving the version history |
| --- | --- |
| Given | I am authenticated as Provider |
| and | I have a role authorising the management of resource descriptions |
| when | I request to view the version history of one of my own resource descriptions  |
| and | an error occurs while retrieving the version history |
| then | the version history is not displayed |
| and | I am informed that the version history cannot be retrieved |

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-13658 - A Provider consults the version history of one of its own resource descriptions](../README.md) (Epic)

