<!--
key: SIMPL-31433
type: Story
summary: "[UI] Provider adds an access policy to a new Resource Description"
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
components: [Resource Offering Editor]
parents: [SIMPL-936]
created: 2026-08-11
updated: 2026-12-01
-->

# SIMPL-31433 - [UI] Provider adds an access policy to a new Resource Description

> **Trace:** [BP05B · SIMPL-10768](../../../../README.md) (L0) › [SIMPL-14688](../../../README.md) (L1) › [SIMPL-14733](../../README.md) (L2) › [SIMPL-936](../README.md) (Epic) › SIMPL-31433 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

### Story card

| | |
| --- | --- |
| As | an authorised Provider managing Resource Descriptions |
| I want | an access policy created from a template to be added to the Resource Description I am creating |
| So that | the policy is included when I submit the Resource Description |

### Acceptance criteria

#### Provider adds an access policy to the Resource Description

| | |
| --- | --- |
| Given | I selected an access-policy template |
| And | I entered the required values |
| When | I confirm the policy in the modal |
| Then | the access-policy backend validates the policy |
| And | a valid policy is added to the current Resource Description in the wizard |
| And | the Resource Description is not submitted by this action alone |

#### Provider submits the Resource Description with an access policy

| | |
| --- | --- |
| Given | a valid access policy is attached to the Resource Description in the wizard |
| When | I submit the Resource Description |
| Then | the access policy is included in the same Resource Description payload |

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
| Given | a valid access policy is attached to the Resource Description in the wizard |
| When | the Resource Description submission fails |
| Then | the UI shows the error |
| And | keeps the wizard data and access policy so I can retry |

### Technical details

- Confirming the policy and submitting the Resource Description are separate actions.
- Confirming a valid policy adds it to the current wizard state.
- Final submission sends the policy in the same Resource Description payload.
- No separate policy persistence endpoint is introduced.
- The exact Resource Description API operation will be linked when the implementation artifact is available.
- This flow works with any predefined access-policy template returned by the policy-template API.

### Additional notes

- Access-policy validation: SIMPL-31407
- Resource Description API: SIMPL-25712
- Policies
- Resource Description UI
- [UX/UI design](https://www.figma.com/design/YZZ6QWqLcVHlNhjnI81Wzm/Catalogue--negotiation-and-transfer-UX-UI)

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-936 - A Provider assigns access policies to a new resource description by using policy template via UI](../README.md) (Epic)

