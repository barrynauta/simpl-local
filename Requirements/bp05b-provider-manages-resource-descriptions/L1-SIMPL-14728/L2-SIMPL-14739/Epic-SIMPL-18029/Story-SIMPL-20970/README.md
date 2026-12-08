<!--
key: SIMPL-20970
type: Story
summary: "[UI] Update application resource type specific metadata to new RD version"
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
parents: [SIMPL-18029]
created: 2025-11-18
updated: 2026-12-01
-->

# SIMPL-20970 - [UI] Update application resource type specific metadata to new RD version

> **Trace:** [BP05B · SIMPL-10768](../../../../README.md) (L0) › [SIMPL-14728](../../../README.md) (L1) › [SIMPL-14739](../../README.md) (L2) › [SIMPL-18029](../README.md) (Epic) › SIMPL-20970 (Story)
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
| I want | to update the application resource type specific metadata of a new version of a resource description via UI |
| so that | I can align the resource description with the latest information related to my resource. |

### Acceptance criteria

| Scenario | A Provider updates application resource type specific metadata of a new version of a resource description via UI |
| --- | --- |
| Given | I am authenticated as a Provider end user |
| and | I have a role authorising the management of resource descriptions |
| and | I am creating a new version of a resource description |
| when | I reach the step "Application metadata" in the wizard |
| then | the application resource type specific metadata are prefilled with the values from the previous version |
| and | I can update the application resource type specific metadata. |

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-18029 - A Provider updates the resource type specific metadata of a new version of a Resource description via UI](../README.md) (Epic)

