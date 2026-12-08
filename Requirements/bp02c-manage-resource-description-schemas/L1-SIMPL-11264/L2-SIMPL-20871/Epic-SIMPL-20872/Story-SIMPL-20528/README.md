<!--
key: SIMPL-20528
type: Story
summary: Governance Authority automatically assigning an initial version number to new schema based on the applicable versioning algorithm
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
components: [Schema Management]
parents: [SIMPL-20872]
created: 2025-11-10
updated: 2026-12-01
-->

# SIMPL-20528 - Governance Authority automatically assigning an initial version number to new schema based on the applicable versioning algorithm

> **Trace:** [BP02C · SIMPL-18787](../../../../README.md) (L0) › [SIMPL-11264](../../../README.md) (L1) › [SIMPL-20871](../../README.md) (L2) › [SIMPL-20872](../README.md) (Epic) › SIMPL-20528 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

### Storycard:

| | |
| --- | --- |
| As | Governance Authority |
| I want | Simpl to automatically assign the initial version number, based on the applicable versioning algorithm, when creating a new schema |
| so that | I could identify each schema version uniquely ensuring traceability |

### Acceptance criteria:

| Scenario | The Governance Authority creates a new schema for given resource type |
| --- | --- |
| Given | I am an API client with a valid authentication token granting the \`GA_SCHEMA_ADMIN\` role |
| When | I send a \`POST\` request with a valid new schema to the POST /schemas endpoint without version number parameter |
| Then | Simpl assigns the initial version number, based on the applicable versioning algorithm for the new schema |

#### Negative scenario:

| Scenario | The Governance Authority’s attempt to create a new schema fails because the initial version number could not be assigned |
| --- | --- |
| Given | I am an API client with a valid authentication token granting the \`GA_SCHEMA_ADMIN\` role |
| When | I send a \`POST\` request with a valid schema to the POST /schemas endpoint without version number parameter |
| And | Simpl fails to assign the initial version number, based on the applicable versioning algorithm for the new schema |
| Then | the service shall respond with a \`500 Internal Server Error\`  Status |

### Technical details:

| |
| --- |
| Schema versioning should be a number in the format, starting from 1 (e.g: 1, 2, 3, etc) |
| Schema version should be defined on API and be incremented every time a new schema version is added |
| The biggest version number should relate to the latest schema version |

### Additional notes:

| |
| --- |
| \[REDACTED\] |
| \[REDACTED\] |
| \[REDACTED\] |
| \[REDACTED\] |
| \[REDACTED\] |
| \[REDACTED\] API definition ticket: \[REDACTED\] |

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-20872 - Governance Authority – automatically assigning initial version number to a new schema using an algorithm](../README.md) (Epic)

