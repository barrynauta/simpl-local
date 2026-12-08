<!--
key: SIMPL-19784
type: Story
summary: "[UI] A Provider requests the revocation of a Resource description via UI"
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
parents: [SIMPL-9764]
created: 2025-10-20
updated: 2026-12-01
-->

# SIMPL-19784 - [UI] A Provider requests the revocation of a Resource description via UI

> **Trace:** [BP05B · SIMPL-10768](../../../../README.md) (L0) › [SIMPL-14699](../../../README.md) (L1) › [SIMPL-14639](../../README.md) (L2) › [SIMPL-9764](../README.md) (Epic) › SIMPL-19784 (Story)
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
| I want | to revoke a Resource description via UI |
| so that | the Resource description cannot be used any more. |

### Acceptance criteria

| Scenario | A Provider requests the revocation of a Resource description via UI - positive case |
| --- | --- |
| Given | I am authenticated as a Provider |
| and | I have a role authorising the management of Resource descriptions |
| and | I am consulting the full contents of a Resource description |
| when | I request to revoke a Resource description |
| then | I am asked to confirm the revocation |
| and | upon confirmation a revocation request is sent to the Governance authority. |
|   |   |
| Scenario | A Provider requests the revocation of a Resource description via UI - declining confirmation |
| Given | I am authenticated as a Provider |
| and | I have a role authorising the management of Resource descriptions |
| and | I am consulting the full contents of a Resource description |
| when | I request to revoke a Resource description |
| and | I am asked to confirm the revocation |
| and | I decline to confirm |
| then | I am guided back to the details view. |
|   |   |
| Scenario | A Provider requests the revocation of a Resource description via UI - API error |
| Given | I am authenticated as Provider |
| and | I have a role authorising the management of resource descriptions |
| and | I am consulting the full contents of a Resource description |
| When | I demand to revoke a resource description |
| and | I have confirmed the revocation |
| and  | the API to revoke the resource description throws an error |
| Then | the revocation of the resource description is not possible |
| and | a notification is shown that  the resource description cannot be revoked. |
|   |   |
| Scenario | A Provider requests the revocation of a Resource description via UI - not authenticated |
| Given | I am not authenticated as Provider |
| When | try to open the resource description management page |
| Then  | I cannot open the resource description management page. |
|   |   |
| Scenario | A Provider requests the revocation of a Resource description via UI  - no role |
| Given | I am authenticated as Provider |
| and  | I do not have a role authorising the management of resource rescriptions |
| When | try to open the resource description management page |
| Then  | I cannot open the resource description management page. |

### Mockups:

| RD Details | Confirmation popup | | |
| --- | --- | --- | --- |
| !image-2026-03-23-12-53-45-950.png | width=428,height=201! | !Confirm.jpg | width=317,height=175! |

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-9764 - A Provider requests the revocation of a resource description via UI or API](../README.md) (Epic)

