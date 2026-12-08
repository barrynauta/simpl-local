<!--
key: SIMPL-31544
type: Story
summary: "[UI] Provider selects an access policy template in the new resource description version wizard"
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
components: [Resource Offering Editor]
parents: [SIMPL-4887]
created: 2026-08-12
updated: 2026-12-01
-->

# SIMPL-31544 - [UI] Provider selects an access policy template in the new resource description version wizard

> **Trace:** [BP05B · SIMPL-10768](../../../../README.md) (L0) › [SIMPL-14728](../../../README.md) (L1) › [SIMPL-14740](../../README.md) (L2) › [SIMPL-4887](../README.md) (Epic) › SIMPL-31544 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

### Storycard

As a Provider authorised to manage resource descriptions, I want to select an access-policy template while creating a new resource-description version, so that I can add an access policy from a reviewed template.

### Acceptance criteria

#### Retrieve the list of access-policy templates

| | |
| --- | --- |
| Given | I am selecting an access-policy template in the new-version wizard |
| When | the available template list is retrieved successfully |
| Then | the UI displays the returned access-policy templates with their user-facing names |

#### Select a template from the list

| | |
| --- | --- |
| Given | the available access-policy templates are displayed |
| When | I select a template and its details are retrieved successfully |
| Then | the selected template and its details are available for preparing the policy |

Field entry remains covered by SIMPL-31545. Adding the policy remains covered by SIMPL-31547.

#### Continue without a selection

| | |
| --- | --- |
| Given | I have not selected an access-policy template |
| When | I continue to the next step |
| Then | the wizard allows me to continue without adding a new access policy |
| And | it does not remove any carried-over policies |

#### No templates are installed

| | |
| --- | --- |
| Given | I am creating a new resource-description version |
| When | I reach the Access policies step |
| And | the template API returns an empty list for kind access |
| Then | the UI shows that no templates are available |
| And | I can continue without adding a new policy |

#### Template retrieval fails

| | |
| --- | --- |
| Given | I am creating a new resource-description version |
| When | I reach the Access policies step |
| And | the template API returns an error |
| Then | the UI shows an error and offers a retry |
| And | no new template can be selected until retrieval succeeds |
| And | I can continue without adding a new policy |

### Technical details

This story covers selection. The field-entry story covers rendering. Policy confirmation and final RD submission are separate actions. The shared API is defined in SIMPL-31345. A failure to retrieve new templates does not remove existing access policies.

### Additional notes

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

