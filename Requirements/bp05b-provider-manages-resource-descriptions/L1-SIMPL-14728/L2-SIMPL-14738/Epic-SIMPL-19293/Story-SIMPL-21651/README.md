<!--
key: SIMPL-21651
type: Story
summary: "[UI] A Provider starts the creation of a new version of a Resource description via UI"
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
parents: [SIMPL-19293]
created: 2025-12-02
updated: 2026-12-01
-->

# SIMPL-21651 - [UI] A Provider starts the creation of a new version of a Resource description via UI

> **Trace:** [BP05B · SIMPL-10768](../../../../README.md) (L0) › [SIMPL-14728](../../../README.md) (L1) › [SIMPL-14738](../../README.md) (L2) › [SIMPL-19293](../README.md) (Epic) › SIMPL-21651 (Story)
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
| I want | to start the creation of a new version of a Resource description via UI |
| so that | I can align the resource description with the latest information related to my resource. |

### Acceptance criteria

| Scenario | A Provider starts the creation of a new version of a resource description via UI - positive case |
| --- | --- |
| Given | I am authenticated as a Provider end user  |
| and  | I have a role authorising the management of resource descriptions |
| and | I am consulting the full contents of a Resource description |
| When | I demand to create a new version of this Resource description (by pressing the "Create New Version" button on the resource description detail view) |
| Then | I am guided to the first step of the wizard based on the latest version of the underlying schema for this resource type (obtained via API). |
|   |   |
| Scenario | A Provider starts the creation of a new version of a resource description via UI - API error |
| Given | I am authenticated as Provider |
| and | I have a role authorising the management of resource descriptions |
| and | I am consulting the full contents of a Resource description |
| When | I demand to create a new version of this Resource description (by pressing the "Create New Version" button on the resource description detail view)Then  |
| and  | the API to retrieve the latest version of the schema of the updated resource description throws an error |
| Then | the creation of a new version of a resource description is not possible |
| and | a notification is shown that a new version of the resource description cannot be created. |
|   |   |
| Scenario | A Provider starts the creation of a new version of a resource description via UI - not authenticated |
| Given | I am not authenticated as Provider |
| When | try to open the resource description management page |
| Then  | I cannot open the resource description management page. |
|   |   |
| Scenario | A Provider starts the creation of a new version of a resource description via UI  - no role |
| Given | I am authenticated as Provider |
| and  | I do not have a role authorising the management of resource rescriptions |
| When | try to open the resource description management page |
| Then  | I cannot open the resource description management page. |

### Additional notes

Trigger for a new version on the detail page:

*\[image: image-2026-02-05-08-52-20-687.png\]*

*\[image: image-2026-02-05-08-51-57-688.png\]*

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19293 - A Provider starts the creation of a new version of a Resource description via UI](../README.md) (Epic)

