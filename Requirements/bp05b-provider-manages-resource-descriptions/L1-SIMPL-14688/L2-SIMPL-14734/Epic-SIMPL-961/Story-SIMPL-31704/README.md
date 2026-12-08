<!--
key: SIMPL-31704
type: Story
summary: "[UI] Provider removes a usage policy from the new resource description"
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
components: [Resource Offering Editor]
parents: [SIMPL-961]
created: 2026-08-14
updated: 2026-12-01
-->

# SIMPL-31704 - [UI] Provider removes a usage policy from the new resource description

> **Trace:** [BP05B · SIMPL-10768](../../../../README.md) (L0) › [SIMPL-14688](../../../README.md) (L1) › [SIMPL-14734](../../README.md) (L2) › [SIMPL-961](../README.md) (Epic) › SIMPL-31704 (Story)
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
| I want | to remove a usage policy from the new resource description at the "Usage policies" step |
| so that | the new resource description only carries the usage policies I want to keep |

### Acceptance criteria:

| Scenario | Provider removes a usage policy from the new resource description |
| --- | --- |
| Given | I am authenticated in the Provider UI with a role authorising the management of resource descriptions |
| And | I am creating a new resource description and the "Usage policies" step lists one or more usage policies added from a template |
| When | I remove one of the listed usage policies |
| Then | the UI removes that usage policy from the set to be saved on the new resource description |
| And | the remaining usage policies stay unchanged and available for editing |

#### Negative scenario

| Scenario | No usage policies are present to remove |
| --- | --- |
| Given | I am authenticated in the Provider UI with a role authorising the management of resource descriptions |
| And | I am creating a new resource description and the "Usage policies" step has no assigned usage policies |
| When | I view the list of usage policies |
| Then | the remove action is not available |
| And | the step shows an empty state for usage policies |

### Technical details:

- Removal operates on the usage policies held in the wizard state; the change is persisted only when the new resource description is submitted.
- A removed usage policy is excluded from the assembled set sent to the existing resource description API on submission.

API definition ticket: \[REDACTED\]

### Additional notes:

- \[REDACTED\]
- \[REDACTED\]

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-961 - A Provider assigns usage policies to a new resource description by using policy template via UI](../README.md) (Epic)

