<!--
key: SIMPL-31579
type: Story
summary: "[UI] Provider saves the updated usage policies on the new resource description version"
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
components: [Resource Offering Editor]
parents: [SIMPL-18030]
created: 2026-08-12
updated: 2026-12-01
-->

# SIMPL-31579 - [UI] Provider saves the updated usage policies on the new resource description version

> **Trace:** [BP05B · SIMPL-10768](../../../../README.md) (L0) › [SIMPL-14728](../../../README.md) (L1) › [SIMPL-14741](../../README.md) (L2) › [SIMPL-18030](../README.md) (Epic) › SIMPL-31579 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

### Storycard

As a Provider authorised to manage resource descriptions, I want to include the usage policies I kept, added or changed in the new resource-description version, so that the submitted version carries the policy set I chose.

### Acceptance criteria

#### Add or save a policy in the wizard

| | |
| --- | --- |
| Given | I entered the required values for a usage-policy template |
| When | I click Add policy for a new policy or Save changes for an edited policy |
| Then | the UI checks the values against the template's field rules |
| And | it copies the template's ODRL policy and fills only the declared slots |
| And | a valid completed policy is added to or replaces its entry in wizard state |
| And | the policy stays in the current wizard until I submit the complete resource description |

#### Submit the complete version

| | |
| --- | --- |
| Given | the new-version wizard contains the usage policies I intend to keep |
| When | I submit the complete resource-description version |
| Then | the UI includes those completed policies in the RD submission payload |
| And | the publication component validates the final policies before publication |
| And | only a successful submission saves those policies with the new version |
| And | the previous published version remains unchanged |

#### Invalid policy values

| | |
| --- | --- |
| Given | required policy values are missing or invalid |
| When | I click Add policy for a new policy or Save changes for an edited policy |
| Then | the UI shows validation feedback |
| And | it keeps the form open with the entered values |
| And | it does not add an invalid policy to the RD |

#### Final submission fails

| | |
| --- | --- |
| Given | I submit the new resource-description version |
| When | the submission fails |
| Then | the UI shows the failure |
| And | retains the wizard data and policy set for correction or retry |
| And | it does not report the new version as published |

#### Unauthorised submission

| | |
| --- | --- |
| Given | I am authenticated without a role authorising management of resource descriptions |
| When | I submit the new resource-description version with its policies |
| Then | the service returns 403 Forbidden |
| And | the policies are not saved |

### Technical details

The template envelope contains an ODRL JSON-LD `policy` and ordered `fields`. The UI uses field names to read values and field paths to replace only declared slots in a copy of the policy. It preserves fixed policy structure. The publication component validates the completed policy and any final policy IDs and asset targets before publication. Browser validation alone does not establish that a policy is valid.

Usage policies do not acquire access-enforcement scopes in this flow. Usage monitoring belongs to HLF4. Keep retained usage policies as completed ODRL policies; do not force every policy into a duty-only structure.

Use the existing RD submission integration linked by SIMPL-25712. Invalidate a prior validation result when the Provider changes the submitted policy values.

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

