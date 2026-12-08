<!--
key: SIMPL-31545
type: Story
summary: "[UI] Provider fills in the access policy template parameters in the new resource description version wizard"
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
components: [Resource Offering Editor]
parents: [SIMPL-4887]
created: 2026-08-12
updated: 2026-12-01
-->

# SIMPL-31545 - [UI] Provider fills in the access policy template parameters in the new resource description version wizard

> **Trace:** [BP05B · SIMPL-10768](../../../../README.md) (L0) › [SIMPL-14728](../../../README.md) (L1) › [SIMPL-14740](../../README.md) (L2) › [SIMPL-4887](../README.md) (Epic) › SIMPL-31545 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

### Storycard

As a Provider authorised to manage resource descriptions, I want to enter values in the selected access-policy template, so that I can prepare an access policy for the new RD version.

### Acceptance criteria

#### Render the template fields

| | |
| --- | --- |
| Given | I selected an access-policy template in the new-version wizard |
| When | its details are retrieved |
| Then | the UI renders its ordered fields using their labels, types and controls |
| And | it retrieves approved choices where the field defines a value source |

#### Retain entered values

| | |
| --- | --- |
| Given | the selected template's fields are displayed |
| When | I enter or change a field value |
| Then | the entered value is retained in the policy draft |

#### Show access-enforcement information

| | |
| --- | --- |
| Given | the selected access template declares intended scopes |
| When | the form is displayed |
| Then | the UI shows that information as read-only |
| And | it does not insert scope metadata into the ODRL policy |

#### Change a template after entering values

| | |
| --- | --- |
| Given | I entered one or more values for the selected template |
| When | I select another template |
| Then | the UI warns me that switching will discard those values and asks me to confirm |
| And | only after I confirm does the UI clear the old values and load the new fields |
| And | if I cancel, the UI keeps the existing template and values |

#### Template details cannot be retrieved

| | |
| --- | --- |
| Given | I selected a template |
| When | retrieval of its details fails |
| Then | the UI shows an error and offers a retry |
| And | it does not display a form from another template |
| And | it does not add the policy until the correct details are available |

### Technical details

This story covers field rendering and value capture. SIMPL-31407 defines validation on policy confirmation. The save/add story defines copying the ODRL policy, filling declared slots and adding the completed policy to wizard state. The UI must support the templates returned by the API without hardcoding a preset count.

Policy confirmation and final submission: SIMPL-31547.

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

- 🔗 [SIMPL-4887 - A Provider updates the access policies of a new version of a Resource description by using policy templatesvia UI](../README.md) (Epic)

