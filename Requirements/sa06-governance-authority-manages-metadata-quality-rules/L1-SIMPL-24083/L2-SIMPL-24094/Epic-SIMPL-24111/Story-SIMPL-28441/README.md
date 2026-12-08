<!--
key: SIMPL-28441
type: Story
summary: "[UI] Participant consult overall metadata quality score and categorization in search overview"
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
parents: [SIMPL-24111]
created: 2026-06-03
updated: 2026-12-01
-->

# SIMPL-28441 - [UI] Participant consult overall metadata quality score and categorization in search overview

> **Trace:** [SA06 · SIMPL-22696](../../../../README.md) (L0) › [SIMPL-24083](../../../README.md) (L1) › [SIMPL-24094](../../README.md) (L2) › [SIMPL-24111](../README.md) (Epic) › SIMPL-28441 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Participant,

**I want to** the search overview UI to display the overall metadata quality score and overall categorization for each resource description,

**so that** I can quickly understand metadata quality outcomes without opening details.

##### Acceptance Criteria

##### AC1

**Given** I am authenticated and can access search results

**When** I execute quick search

**Then** each returned resource description row in the search overview displays \`overallScore\` and \`overallCategory\` when QAR data exists.

##### AC2

**Given** I am authenticated and can access search results

**When** I execute advanced search

**Then** each returned resource description row in the search overview displays \`overallScore\` and \`overallCategory\` when QAR data exists.

##### AC3

**Given** a returned resource description has no QAR

**When** search results are rendered

**Then** the UI shows a defined empty state for quality fields (*Not available*)

**And** rendering of the search overview continues without failure.

##### AC4

**Given** authorization rules restrict access to some resource descriptions

**When** quick search or advanced search is executed

**Then** unauthorized resources are not shown

**And** quality values are not exposed for unauthorized resources.

##### AC5

**Given** the backend does not provide \`overallScore\` or \`overallCategory\` due to an error

**When** the UI processes the response

**Then** the UI shows a clear error-message similar to other back-end errors

**And** logs a client-side error event for observability.

#### Mockup

*\[image: image-2026-06-29-08-22-12-621.png\]*

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24111 - A Participant consults the overall metadata quality scores for a specific resource description via UI and API](../README.md) (Epic)

