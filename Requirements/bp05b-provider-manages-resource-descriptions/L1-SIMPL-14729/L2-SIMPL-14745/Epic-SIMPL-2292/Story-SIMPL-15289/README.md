<!--
key: SIMPL-15289
type: Story
summary: Automatically populate the provider id on the resource description
status: DevTeam PBI is ready for Implementation check
priority: Critical
impact_on: Technical
to_integrate: "Yes"
parents: [SIMPL-2292]
created: 2025-07-10
updated: 2026-12-01
-->

# SIMPL-15289 - Automatically populate the provider id on the resource description

> **Trace:** [BP05B · SIMPL-10768](../../../../README.md) (L0) › [SIMPL-14729](../../../README.md) (L1) › [SIMPL-14745](../../README.md) (L2) › [SIMPL-2292](../README.md) (Epic) › SIMPL-15289 (Story)
>
> **Story** · 🟢 **Developed** · Impact on: **Technical** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

### Storycard

| | |
| --- | --- |
| As a | Provider |
| I want | that my technical provider identifier is automatically in a new resource description when creating it via UI |
| so that | the resource description can be identified as my own. |

### Acceptance criteria

**Positive case**

| | |
| --- | --- |
| Given | I am authenticated as a provider |
| and | I create a new resource description in the UI |
| when | I submit the filled resource description to the backend |
| Then | the provider ID is automatically set in the new resource description. |

**Negative Case**

| | |
| --- | --- |
| Given | I am authenticated as a provider |
| and | I create a new resource description in the UI |
| when | I the provider ID cannot be retrieved and set automatically |
| Then | I am not able to submit the resource description |
| and | I receive a comprehensive error message |

### Technical Information

- On resource description we need to link the IAA provider-id on the resource description
- Relevant API's
  - \[REDACTED\] this is the page that describes how it works, note that the method - **GET /credential/my-id** \*\* **is replaced by GET /credentials** and the page will be updated ASAP.
  - \[REDACTED\]    see component #14 – Tier 2 Authentication Provider **Credential GET /credentials** method
- \[REDACTED\]  to get information on Identification, Authentication & Authorisatio

Properties in the schema to be set:

- `providedBy`

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2292 - A Provider signs and submits a new Resource description or a new version of a Resource description](../README.md) (Epic)

