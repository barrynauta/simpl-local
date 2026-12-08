<!--
key: SIMPL-31703
type: Story
summary: "[UI] Provider removes an access policy from the new resource description"
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
components: [Resource Offering Editor]
parents: [SIMPL-936]
created: 2026-08-14
updated: 2026-12-01
-->

# SIMPL-31703 - [UI] Provider removes an access policy from the new resource description

> **Trace:** [BP05B · SIMPL-10768](../../../../README.md) (L0) › [SIMPL-14688](../../../README.md) (L1) › [SIMPL-14733](../../README.md) (L2) › [SIMPL-936](../README.md) (Epic) › SIMPL-31703 (Story)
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
| I want | to remove an access policy from the new resource description at the "Access policies" step |
| so that | the new resource description only carries the access policies I want to keep |

### Acceptance criteria:

| Scenario | Provider removes an access policy from the new resource description |
| --- | --- |
| Given | I am authenticated in the Provider UI with a role authorising the management of resource descriptions |
| And | I am creating a new resource description and the "Access policies" step lists one or more access policies added from a template |
| When | I remove one of the listed access policies |
| Then | the UI removes that access policy from the set to be saved on the new resource description |
| And | the remaining access policies stay unchanged and available for editing |

#### Negative scenario

| Scenario | No access policies are present to remove |
| --- | --- |
| Given | I am authenticated in the Provider UI with a role authorising the management of resource descriptions |
| And | I am creating a new resource description and the "Access policies" step has no assigned access policies |
| When | I view the list of access policies |
| Then | the remove action is not available |
| And | the step shows an empty state for access policies |

### Technical details:

- Removal operates on the access policies held in the wizard state; the change is persisted only when the new resource description is submitted.
- A removed access policy is excluded from the assembled set sent to the existing resource description API on submission.

API definition ticket: \[REDACTED\]

### Additional notes:

- \[REDACTED\]
- \[REDACTED\]

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-936 - A Provider assigns access policies to a new resource description by using policy template via UI](../README.md) (Epic)

