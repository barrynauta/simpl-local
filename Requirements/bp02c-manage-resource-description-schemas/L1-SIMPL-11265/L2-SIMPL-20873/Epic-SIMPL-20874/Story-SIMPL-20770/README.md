<!--
key: SIMPL-20770
type: Story
summary: "[UI] Remove version number field from Create Schema Version screen"
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
components: [Schema Management]
parents: [SIMPL-20874]
created: 2025-11-14
updated: 2026-12-01
-->

# SIMPL-20770 - [UI] Remove version number field from Create Schema Version screen

> **Trace:** [BP02C · SIMPL-18787](../../../../README.md) (L0) › [SIMPL-11265](../../../README.md) (L1) › [SIMPL-20873](../../README.md) (L2) › [SIMPL-20874](../README.md) (Epic) › SIMPL-20770 (Story)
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
| I want | Simpl to automatically assign the next version number, based on the applicable versioning algorithm |
| so that | I can create a new schema version via UI without entering the version number |

### Acceptance criteria:

| | |
| --- | --- |
| Scenario | **The Governance Authority creates new schema version** |
| Given | I am logged in as a user into the governance management UI that has the GA_SCHEMA_ADMIN role |
| and | I navigate to the action button of a schema |
| When | I initiate the "Create New Version" action (e.g., by clicking a New Version button). |
| Then | the UI to create a new schema version is displayed |
| And | the UI does not include a field for providing the version number |

| Scenario | The Governance Authority creates new schema version |
| --- | --- |
| Given | I am logged in as a user into the governance management UI that has the GA_SCHEMA_ADMIN role |
| and | I navigate to the action button of a schema |
| When | I initiate the "Create New Version" action (e.g., by clicking a New Version button). |
| and | I fill in all required fields in the form, **without** a version number field |
| and | I upload a valid schema definition file (e.g., a `.ttl` file) |
| and | I submit the form |
| Then | the UI shall send a `POST` request to the `/schemas/{schemaName}/versions` endpoint with the form data as `multipart/form-data excluding version number parameter` |
| and |  Simpl automatically assign the next version number, based on the applicable versioning algorithm |
| and |  API shall respond with a `201 Created` HTTP status |
| and | I should be redirected back to the list of schema's page, where the newly created version is now visible in the version list |

#### Negative scenario:

| | |
| --- | --- |
| Given | I am logged in as a user into the governance management UI that has the GA_SCHEMA_ADMIN role |
| and | I navigate to the action button of schema |
| When | I initiate the "Create New Version" action (e.g., by clicking a New Version button). |
| and | I fill in all required fields in the form, **without** a version number field, which should be removed from UI |
| and | I upload a valid schema definition file (e.g., a `.ttl` file) |
| and | I submit the form |
| Then | the UI shall send a `POST` request to the `/schemas/{schemaName}/versions` endpoint with the form data as `multipart/form-data excluding version number parameter` |
| and | API returns an error |
| and | Then the UI remains on the list of schema's page and displays an error message explaining the failure (e.g., showing the details field content of the response") |

### Technical details:

| |
| --- |
| Schema version number input field should be removed from the form for New Schema Version creation |
| Schema version number should be removed from API POST call |
| SMS API should automatically increase version number of the schema by 1 |

### Mockups:

Figma link: \[https://www.figma.com/design/Y2fWImqAY9iBpouebp41Dh/schema-managment?node-id=64-9997&t=q3z9XXlGZfvkHxt4-0\]

*\[image: image-2025-11-14-16-31-28-379.png\]*

### Additional notes:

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

- 🔗 [SIMPL-20874 - Governance Authority – automatically assigning a version number to new version of a schema using an algorithm](../README.md) (Epic)

