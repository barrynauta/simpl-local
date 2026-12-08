<!--
key: SIMPL-31546
type: Story
summary: "[UI] Provider removes an access policy from the new resource description version"
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
components: [Resource Offering Editor]
parents: [SIMPL-4887]
created: 2026-08-12
updated: 2026-12-01
-->

# SIMPL-31546 - [UI] Provider removes an access policy from the new resource description version

> **Trace:** [BP05B · SIMPL-10768](../../../../README.md) (L0) › [SIMPL-14728](../../../README.md) (L1) › [SIMPL-14740](../../README.md) (L2) › [SIMPL-4887](../README.md) (Epic) › SIMPL-31546 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

### Storycard

As a Provider authorised to manage resource descriptions, I want to remove an access policy while preparing a new resource-description version, so that the new version contains only the policies I choose to keep.

### Acceptance criteria

#### Remove an access policy

| | |
| --- | --- |
| Given | I am preparing a new resource-description version |
| And | its access policies include a policy I want to remove |
| When | I choose Remove for that policy |
| Then | the policy is removed immediately from the resource description I am preparing |
| And | the remaining policies stay unchanged |
| And | the previously published resource description stays unchanged |

#### Submit after removing a policy

| | |
| --- | --- |
| Given | I removed an access policy while preparing a new resource-description version |
| When | I submit the completed resource description |
| Then | the submitted policy set excludes the removed policy |

#### No access policies are present

| | |
| --- | --- |
| Given | the resource description I am preparing has no access policies |
| When | I view its access policies |
| Then | the UI shows an empty list |
| And | no policy removal action is available |

### Technical details

- Remove acts directly on the policy set held in wizard state, without a confirmation dialog.
- The change is persisted only when the complete resource-description version is submitted through the existing RD API.
- A saved policy that cannot be reopened through its template can still be removed. If it is retained as one saved policy document, removal applies to that document as a whole.
- This story covers removal. Template selection, field entry and final submission are covered separately.

### Additional notes

- \[REDACTED\]
- \[REDACTED\]
- Shared policy-template API definition, SIMPL-31345
- R08 technical description

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-4887 - A Provider updates the access policies of a new version of a Resource description by using policy templatesvia UI](../README.md) (Epic)

