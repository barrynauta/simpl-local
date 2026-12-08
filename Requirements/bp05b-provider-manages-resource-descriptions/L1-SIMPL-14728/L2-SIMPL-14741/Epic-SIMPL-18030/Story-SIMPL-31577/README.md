<!--
key: SIMPL-31577
type: Story
summary: "[UI] Provider fills in the usage policy template parameters in the new resource description version wizard"
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
components: [Resource Offering Editor]
parents: [SIMPL-18030]
created: 2026-08-12
updated: 2026-12-01
-->

# SIMPL-31577 - [UI] Provider fills in the usage policy template parameters in the new resource description version wizard

> **Trace:** [BP05B · SIMPL-10768](../../../../README.md) (L0) › [SIMPL-14728](../../../README.md) (L1) › [SIMPL-14741](../../README.md) (L2) › [SIMPL-18030](../README.md) (Epic) › SIMPL-31577 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

### Storycard

As a Provider authorised to manage resource descriptions, I want to enter values in the selected usage-policy template, so that I can prepare a usage policy for the new RD version.

### Acceptance criteria

#### Render the template fields

| | |
| --- | --- |
| Given | I selected a usage-policy template in the new-version wizard |
| When | its details are retrieved |
| Then | the UI renders its ordered fields using their labels, types and controls |
| And | it retrieves approved choices where the field defines a value source |

#### Keep entered values

| | |
| --- | --- |
| Given | the selected template's fields are displayed |
| When | I enter or change a field value |
| Then | the wizard keeps that value in the policy draft |

#### Change a template after entering values

| | |
| --- | --- |
| Given | I entered one or more values for the selected template |
| When | I select another template |
| Then | the UI asks me to confirm that those values will be discarded |
| And | confirmation clears the old values and loads the new fields |
| And | cancellation keeps the existing template and values |

#### Template details cannot be retrieved

| | |
| --- | --- |
| Given | I selected a template |
| When | retrieval of its details fails |
| Then | the UI shows an error and offers a retry |
| And | it does not display a form from another template |
| And | it does not add the policy until the correct details are available |

### Technical details

Usage-policy forms do not display the catalogue/negotiation/transfer selector used by access policies. Any future monitoring metadata must follow the HLF4 contract.

This story covers field rendering and value capture. SIMPL-31454 defines validation on policy confirmation. The save/add story defines copying the ODRL policy, filling declared slots and adding the completed policy to wizard state. The UI must support the templates returned by the API without hardcoding a preset count.

Policy confirmation and final submission: SIMPL-31579.

### Additional notes

- API definition ticket: \[REDACTED\]
- \[REDACTED\]
- \[REDACTED\]
- Shared policy-template API definition, SIMPL-31345
- R08 ODRL template technical description
- ODRL template architecture rationale

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-18030 - A Provider updates the usage policies of a new version of a resource description by using policy template via UI](../README.md) (Epic)

