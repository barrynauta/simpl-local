<!--
key: SIMPL-9838
type: Story
summary: Display self-description details
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
parents: [SIMPL-12905]
created: 2025-01-20
updated: 2026-12-01
-->

# SIMPL-9838 - Display self-description details

> **Trace:** [BP05B · SIMPL-10768](../../../../README.md) (L0) › [SIMPL-12897](../../../README.md) (L1) › [SIMPL-12903](../../README.md) (L2) › [SIMPL-12905](../README.md) (Epic) › SIMPL-9838 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

### Storycard

| | |
| --- | --- |
| As a | Provider end user |
| I want | to be able to see the details of one of my self-descriptions |
| so that | I can inform myself about the details and decide if any action should be taken. |

### Acceptance criteria

| | |
| --- | --- |
| Scenario | A provider consults the details of one of its own Resource descriptions in the UI - positive case |
| Given | I am authenticated as Provider |
| and | I have a role authorising the management of Resource Descriptions |
| and | I am consulting the overview of Resource descriptions |
| and | there is a Resource description published by me |
| when | I open the resource description details page |
| then | all details of the selected Resource description are shown. |
|   |   |
| Scenario | A provider consults the details of one of its own Resource descriptions in the UI - negative case |
| Given | I am authenticated as Provider |
| and | I have a role authorising the management of Resource Descriptions |
| and | I am consulting the overview of Resource descriptions |
| and | there is a Resource description published by me |
| when | I open the Resource description details page |
| and | the API returns an error |
| then | an error message showing the error description is shown. |

*Note: as this screen can only be reached if there exists at least one Resource description of the Provider, a negative case for "no Resource description" does not exist.*

| Scenario | A user is not authenticated as Provider |
| --- | --- |
| When | I am not autenticated as Provider |
| Then | I cannot access Resource description management in the UI. |
|   |   |
| Scenario | A user does not have role authorising the management of Resource Descriptions |
| Given | I am autenticated as Provider |
| When | I do not have a role authorising the management of Resource Descriptions |
| Then | I cannot access Resource description management in the UI. |

### Technical Info

The details of the selfdestruction should be based on the schema (labels of the fields, which fields are shown and such).

UI Mockup:

*\[image: image-2025-10-13-11-34-55-959.png\]*

### Additional Notes

API implementation story: \[REDACTED\]

UI for the list of Resource descriptions: \[REDACTED\]

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-12905 - A Provider consults the full contents of one of its own Resource descriptions via UI and API](../README.md) (Epic)

