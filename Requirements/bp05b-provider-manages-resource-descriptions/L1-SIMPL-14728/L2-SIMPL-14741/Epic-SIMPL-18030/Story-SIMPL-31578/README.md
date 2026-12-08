<!--
key: SIMPL-31578
type: Story
summary: "[UI] Provider removes a usage policy from the new resource description version"
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
components: [Resource Offering Editor]
parents: [SIMPL-18030]
created: 2026-08-12
updated: 2026-12-01
-->

# SIMPL-31578 - [UI] Provider removes a usage policy from the new resource description version

> **Trace:** [BP05B · SIMPL-10768](../../../../README.md) (L0) › [SIMPL-14728](../../../README.md) (L1) › [SIMPL-14741](../../README.md) (L2) › [SIMPL-18030](../README.md) (Epic) › SIMPL-31578 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

### Storycard:

| | |
| --- | --- |
| As | a Provider with a role authorising the management of resource descriptions |
| I want | to remove a usage policy from the new resource description version at the "Usage policies" step |
| so that | the new version only carries the usage policies I want to keep |

### Acceptance criteria:

| Scenario | Provider removes a usage policy from the new version |
| --- | --- |
| Given | I am authenticated in the Provider UI with a role authorising the management of resource descriptions |
| And | the "Usage policies" step lists one or more usage policies carried over from the previous version or added from a template |
| When | I remove one of the listed usage policies |
| Then | the UI removes that usage policy from the set to be saved on the new version |
| And | the remaining usage policies stay unchanged and available for editing |

#### Negative scenario

| Scenario | No usage policies are present to remove |
| --- | --- |
| Given | I am authenticated in the Provider UI with a role authorising the management of resource descriptions |
| And | the "Usage policies" step has no assigned usage policies |
| When | I view the list of usage policies |
| Then | the remove action is not available |
| And | the step shows an empty state for usage policies |

### Technical details:

- Removal operates on the usage policies held in the wizard state; the change is persisted only when the new version is submitted.
- A removed usage policy is excluded from the assembled set sent to the existing resource description API on submission.

API definition ticket: \[REDACTED\]

### Additional notes:

- \[REDACTED\]
- \[REDACTED\]

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-18030 - A Provider updates the usage policies of a new version of a resource description by using policy template via UI](../README.md) (Epic)

