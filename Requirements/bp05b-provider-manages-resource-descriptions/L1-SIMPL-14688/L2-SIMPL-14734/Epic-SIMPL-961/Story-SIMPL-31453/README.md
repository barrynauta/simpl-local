<!--
key: SIMPL-31453
type: Story
summary: "[UI] Provider fills in the usage policy template parameters in the resource description wizard"
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
components: [Resource Offering Editor]
parents: [SIMPL-961]
created: 2026-08-11
updated: 2026-12-01
-->

# SIMPL-31453 - [UI] Provider fills in the usage policy template parameters in the resource description wizard

> **Trace:** [BP05B · SIMPL-10768](../../../../README.md) (L0) › [SIMPL-14688](../../../README.md) (L1) › [SIMPL-14734](../../README.md) (L2) › [SIMPL-961](../README.md) (Epic) › SIMPL-31453 (Story)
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
| I want | the Usage policies step to show the fields of the selected template |
| So that | I can enter the values needed for a usage policy |

### Acceptance criteria

#### Provider fills in a usage-policy template

| | |
| --- | --- |
| Given | I am authenticated as a Provider authorised to manage Resource Descriptions |
| And | I selected a usage-policy template in the Resource Description wizard |
| When | the template details are loaded |
| Then | the UI displays the fields, labels and guidance described by the template |
| And | stores the values I enter in the wizard state |

#### Provider changes the selected template

| | |
| --- | --- |
| Given | I selected a usage-policy template |
| And | I entered one or more values |
| When | I choose a different template |
| Then | the UI asks me to confirm that the entered values will be discarded |
| And | confirming the change clears those values and displays the new template fields |
| And | cancelling the change keeps the current template and values |

#### Template details cannot be retrieved

| | |
| --- | --- |
| Given | I selected a usage-policy template |
| When | the template details cannot be retrieved |
| Then | the UI shows an error and offers a retry |
| And | no parameter fields are displayed |
| And | the policy cannot be added until the details are available |

### Technical details

- This story covers displaying template fields and keeping entered values in the wizard state.
- The form is built from the selected template details and must work with any predefined usage-policy template returned by the API.
- Concrete fields are not listed in this story.
- Usage-policy templates do not use the access-policy "Applies during" scopes.
- SIMPL-31454 covers validation when the Provider confirms the policy.
- SIMPL-31455 covers creating the policy instance, attaching it to the wizard state and including it in the final Resource Description submission.

### Additional notes

- Usage-template details: SIMPL-31386
- Validation: SIMPL-31454
- Resource Description submission: SIMPL-31455
- Policies
- Resource Description UI

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-961 - A Provider assigns usage policies to a new resource description by using policy template via UI](../README.md) (Epic)

