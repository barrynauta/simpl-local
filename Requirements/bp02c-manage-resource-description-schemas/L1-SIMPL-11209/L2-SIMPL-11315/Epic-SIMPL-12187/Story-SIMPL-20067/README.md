<!--
key: SIMPL-20067
type: Story
summary: "[UI] Governance Authority retrieving the contents of latest version of a schema via UI"
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
components: [Schema Management]
parents: [SIMPL-12187]
created: 2025-10-28
updated: 2026-12-01
-->

# SIMPL-20067 - [UI] Governance Authority retrieving the contents of latest version of a schema via UI

> **Trace:** [BP02C · SIMPL-18787](../../../../README.md) (L0) › [SIMPL-11209](../../../README.md) (L1) › [SIMPL-11315](../../README.md) (L2) › [SIMPL-12187](../README.md) (Epic) › SIMPL-20067 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

### Storycard

| | |
| --- | --- |
| As | Governance Authority user |
| I want | to retrieve the contents of the latest version of a specific schema via UI |
| so that | I can review and edit the SHACL content of the latest version of the schema |

### Acceptance criteria

| Scenario | The Governance Authority retrieves the content of the latest schema on the UI |
| --- | --- |
| Given | I am logged into the governance management portal with a user account that has the GA_SCHEMA_VIEWER or higher role |
| and | I retrieved the list of schemas and the list of schemas is displayed in the UI |
| When | I navigate to the list of actions for a specific schema |
| and | I click the download button of the specific schema |
| Then | UI calls GET /schemas/{schemaName} on my behalf |
| and | UI provides immediate feedback, downloading the raw SHACL content of the latest published schema version |

#### Negative scenario: download error

| | |
| --- | --- |
| Given | I am logged into the governance management portal with a user account that has the GA_SCHEMA_VIEWER or higher role |
| and | I retrieve the list of schemas and the list of schemas is displayed in the UI |
| When | I navigate to the list of actions for a specific schema |
| and | I click the download button of the specific schema |
| and | UI calls GET /schemas/{schemaName} on my behalf |
| and  | API returns an error |
| Then | the UI remains on the form and displays a user-friendly message explaining the failure (e.g., "An error occurred while downloading the schema. Please update the page and try again.") |

### Technical details

| |
| --- |
| Download button should be added as a first point in the actions list |
| UI should use API GET endpoint to retrieve schemas metadata and version information API implemented in: \[REDACTED\]  |
| UI should provide proper error messages for negative scenarios (above) |
| The UI should adhere to the design principles: \[REDACTED\]  |

### Mockups:

Figma link: \[https://www.figma.com/design/Y2fWImqAY9iBpouebp41Dh/schema-managment?node-id=55-20841&t=gc2S95JVZCOKrP96-0\]

### *\[image: image-2025-10-30-17-53-10-260.png\]*

### Additional notes

| |
| --- |
| \[REDACTED\] |
| \[REDACTED\] |
| \[REDACTED\] |
| \[REDACTED\] |
| \[REDACTED\] |
| \[REDACTED\] |

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-12187 - Governance Authority - retrieving schemas and their versions via UI and API](../README.md) (Epic)

