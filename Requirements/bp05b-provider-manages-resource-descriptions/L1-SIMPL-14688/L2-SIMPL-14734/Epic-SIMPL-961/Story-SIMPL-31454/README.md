<!--
key: SIMPL-31454
type: Story
summary: "[UI] Provider sees inline validation feedback for usage policy template parameters"
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
components: [Resource Offering Editor]
parents: [SIMPL-961]
created: 2026-08-11
updated: 2026-12-01
-->

# SIMPL-31454 - [UI] Provider sees inline validation feedback for usage policy template parameters

> **Trace:** [BP05B · SIMPL-10768](../../../../README.md) (L0) › [SIMPL-14688](../../../README.md) (L1) › [SIMPL-14734](../../README.md) (L2) › [SIMPL-961](../README.md) (Epic) › SIMPL-31454 (Story)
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
| I want | clear validation feedback when I confirm a usage policy |
| So that | I can correct invalid values before adding the policy |

### Acceptance criteria

#### Valid values pass validation

| | |
| --- | --- |
| Given | I completed the fields of a usage-policy template with valid values |
| When | I confirm the policy in the modal |
| Then | the usage-policy backend validates the policy |
| And | no validation errors are shown |
| And | the valid policy can be added to the Resource Description |

#### Invalid values block confirmation

| | |
| --- | --- |
| Given | one or more values do not meet the selected template's rules |
| When | I confirm the policy in the modal |
| Then | the usage-policy backend validates the policy |
| And | the UI shows a clear message for each invalid value |
| And | the modal remains open |
| And | the policy is not added to the Resource Description |

#### Missing required values block confirmation

| | |
| --- | --- |
| Given | one or more required values are missing |
| When | I confirm the policy in the modal |
| Then | the UI shows which values are required |
| And | the modal remains open |
| And | the policy is not added to the Resource Description |

#### Provider corrects invalid values

| | |
| --- | --- |
| Given | validation errors are shown |
| When | I correct the values and confirm the policy again |
| Then | the policy is validated again |
| And | resolved errors are cleared |
| And | the valid policy can be added to the Resource Description |

### Technical details

- The required validation trigger is confirmation of the policy in the modal.
- Earlier field feedback may also be shown, but it does not replace validation on confirmation.
- Validation uses the rules supplied by the selected template; concrete fields and rules are not listed in this story.
- SIMPL-31453 covers displaying the template fields and keeping entered values.
- This story covers validation messages and blocking confirmation when values are invalid.
- SIMPL-31455 covers adding a valid policy to the wizard and including it in the final Resource Description submission.

### Additional notes

- Usage-template details: SIMPL-31386
- Template fields: SIMPL-31453
- Resource Description submission: SIMPL-31455
- Policies
- Resource Description UI

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-961 - A Provider assigns usage policies to a new resource description by using policy template via UI](../README.md) (Epic)

