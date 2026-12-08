<!--
key: SIMPL-31455
type: Story
summary: "[UI] Provider adds a usage policy to a new Resource Description"
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "No"
components: [Resource Offering Editor]
parents: [SIMPL-961]
created: 2026-08-11
updated: 2026-12-01
-->

# SIMPL-31455 - [UI] Provider adds a usage policy to a new Resource Description

> **Trace:** [BP05B · SIMPL-10768](../../../../README.md) (L0) › [SIMPL-14688](../../../README.md) (L1) › [SIMPL-14734](../../README.md) (L2) › [SIMPL-961](../README.md) (Epic) › SIMPL-31455 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **No**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

### Story card

| | |
| --- | --- |
| As | an authorised Provider managing Resource Descriptions |
| I want | a usage policy created from a template to be added to the Resource Description I am creating |
| So that | the policy is included when I submit the Resource Description |

### Acceptance criteria

#### Provider adds a usage policy to the Resource Description

| | |
| --- | --- |
| Given | I selected a usage-policy template |
| And | I entered the required values |
| When | I confirm the policy in the modal |
| Then | the usage-policy backend validates the policy |
| And | a valid policy is added to the current Resource Description in the wizard |
| And | the Resource Description is not submitted by this action alone |

#### Provider submits the Resource Description with a usage policy

| | |
| --- | --- |
| Given | a valid usage policy is attached to the Resource Description in the wizard |
| When | I submit the Resource Description |
| Then | the usage policy is included in the same Resource Description payload |

#### Policy validation fails

| | |
| --- | --- |
| Given | I entered invalid policy values |
| When | I confirm the policy in the modal |
| Then | the policy is not added to the Resource Description |
| And | the modal remains open with validation feedback |

#### Resource Description submission fails

| | |
| --- | --- |
| Given | a valid usage policy is attached to the Resource Description in the wizard |
| When | the Resource Description submission fails |
| Then | the UI shows the error |
| And | keeps the wizard data and usage policy so I can retry |

### Technical details

- Confirming the policy and submitting the Resource Description are separate actions.
- Confirming a valid policy adds it to the current wizard state.
- Final submission sends the policy in the same Resource Description payload.
- No separate policy persistence endpoint is introduced.
- The exact Resource Description API operation will be linked when the implementation artifact is available.
- This flow works with any usage-policy template returned by the policy-template API.
- Usage policies do not use the access-policy "Applies during" scopes.

### Additional notes

- Usage-policy validation: SIMPL-31454
- Resource Description API: SIMPL-25712
- Policies
- Resource Description UI
- [UX/UI design](https://www.figma.com/design/YZZ6QWqLcVHlNhjnI81Wzm/Catalogue--negotiation-and-transfer-UX-UI)

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-961 - A Provider assigns usage policies to a new resource description by using policy template via UI](../README.md) (Epic)

