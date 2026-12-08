<!--
key: SIMPL-28426
type: Story
summary: "[UI] Provider consult detailed metadata quality scores and full QAR for a specific resource description"
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
parents: [SIMPL-24112]
created: 2026-06-02
updated: 2026-12-01
-->

# SIMPL-28426 - [UI] Provider consult detailed metadata quality scores and full QAR for a specific resource description

> **Trace:** [SA06 · SIMPL-22696](../../../../README.md) (L0) › [SIMPL-24083](../../../README.md) (L1) › [SIMPL-24095](../../README.md) (L2) › [SIMPL-24112](../README.md) (Epic) › SIMPL-28426 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Provider,

**I want to** consult detailed metadata quality scores for a specific resource description via UI or API,

**so that** I can understand the quality of my metadata per dimension and per rule and improve it where necessary.

##### Technical Details:

- Extend the catalogue-search-ui so that, besides the details page for the self-description, the user can also inspect the Quality Assessment Record.
- The catalogue-search-ui retrieves the Quality Assessment Record from the Catalogue using a new dedicated endpoint.

*\[image: image-2026-06-02-15-30-44-765.png\]*

##### Acceptance Criteria

##### AC1

**Given** I am authenticated as a Provider

**And** I have access rights to a specific resource description

**When** I navigate to the resource description details page in the UI

**Then** Simpl-Open displays the full Quality Assessment Record for that resource description.

##### AC2

**Given** I am authenticated as a Provider

**And** I have access rights to a specific resource description

**When** I navigate to the resource description details page in the UI

**And** the full Quality Assessment Record is displayed

**Then** it includes the metadata quality score for each dimension

**And** includes the metadata quality classification for each dimension

**And** includes the result of individual quality rules linked to each dimension.

##### AC3

**Given** I am authenticated as a Provider

**And** I have access rights to a specific resource description

**And** no Quality Assessment Record exists for the resource description

**When** I navigate to the resource description details page in the UI

**Then** Simpl-Open displays the resource description

**And** returns QAR fields as null or empty.

##### AC4

**Given** I am authenticated as a Provider

**And** I do not have access rights to the requested resource description

**When** the request is processed

**Then** Simpl-Open returns an authorization error.

##### AC5

**Given** I am authenticated as a Provider

**And** I navigate to the resource description details page in the UI

**When** the QAR endpoint is unavailable or returns an unexpected error

**Then** Simpl-Open displays an error message to the user using the standard error handling mechanism

#### Mockup

Extend the Details page with a Quality Assesment Record entry.

#### *\[image: image-2026-06-30-09-10-26-997.png\]*

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24112 - A Provider consults detailed metadata quality scores for a specific resource description via the UI and API](../README.md) (Epic)

