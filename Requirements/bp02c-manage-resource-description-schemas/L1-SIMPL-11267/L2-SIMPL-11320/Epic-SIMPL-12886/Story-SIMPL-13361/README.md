<!--
key: SIMPL-13361
type: Story
summary: "[UI] Governance Authority revoking a schema via UI"
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
components: [Schema Management]
parents: [SIMPL-12886]
created: 2025-05-15
updated: 2026-12-01
-->

# SIMPL-13361 - [UI] Governance Authority revoking a schema via UI

> **Trace:** [BP02C · SIMPL-18787](../../../../README.md) (L0) › [SIMPL-11267](../../../README.md) (L1) › [SIMPL-11320](../../README.md) (L2) › [SIMPL-12886](../README.md) (Epic) › SIMPL-13361 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

### Storycard

| | |
| --- | --- |
| As | Governance Authority Administrator |
| I want | to revoke a schema through the schema management UI |
| so that | I can prevent further use of an outdated or problematic schema in the dataspace |

### Acceptance criteria

| Scenario | The Governance Authority revokes a schema through the UI |
| --- | --- |
| Given | I am logged into the UI of the Governance Authority with a user account that has the GA_SCHEMA_ADMIN role |
| and | the list of schemas is displayed, as well as a Revoke action button |
| When | I request to revoke the schema by clicking on "Revoke" button |
| and | I confirm the action in the popup by clicking on 'confirm' button (mockup below)  |
| and | the UI calls PATCH /schemas/{schemaName} and request body {"status": "REVOKED"}  |
| and | the revocation of the schema is successful |
| Then | the schema list is refreshed showing that the schema is REVOKED |
| and | the success message is displayed: "Schema "{schema_name}" revoked successfully." |

**Negative scenario**

| Scenario | The Governance Authority revokes a schema through the UI |
| --- | --- |
| Given | I am logged into the UI of the Governance Authority with a user account that has the GA_SCHEMA_ADMIN role |
| and | the list of schemas is displayed, as well as a Revoke action button |
| When | I request to revoke the schema by clicking on "Revoke" button |
| and | I confirm the action in the popup by clicking on 'confirm' button (mockup below)  |
| and | the UI calls PATCH /schemas/{schemaName} and request body {"status": "REVOKED"}  |
| and | the call returns with 403 Forbidden error |
| Then | Error notification showing the detail of the error message |
| and | "Status" of the schema is not updated with REVOKED value in the schema list |

| | |
| --- | --- |
| Given | I am logged into the UI of the Governance Authority with a user account that has the GA_SCHEMA_ADMIN role |
| and | the list of schemas is displayed, as well as a Revoke action button |
| When | I request to revoke the schema by clicking on "Revoke" button |
| and | I confirm the action in the popup by clicking on 'confirm' button (mockup below)  |
| and | the UI calls PATCH /schemas/{schemaName} and request body {"status": "REVOKED"}  |
| and | the call returns with 400 Bad request error |
| Then | Error notification showing the detail of the error message |
| and | "Status" of the schema is not updated with REVOKED value in the schema list |

| | |
| --- | --- |
| Given | I am logged into the UI of the Governance Authority with a user account that has the GA_SCHEMA_ADMIN role |
| and | the list of schemas is displayed, as well as a Revoke action button |
| When | I request to revoke the schema by clicking on "Revoke" button |
| and | I confirm the action in the popup by clicking on 'confirm' button (mockup below)  |
| and | the UI calls PATCH /schemas/{schemaName} and request body {"status": "REVOKED"}  |
| and | the call returns with 404 Resource not found error |
| Then | Error notification showing the detail of the error message |
| and | "Status" of the schema is not updated with REVOKED value in the schema list |

| | |
| --- | --- |
| Given | I am logged into the UI of the Governance Authority with a user account that has the GA_SCHEMA_ADMIN role |
| and | the list of schemas is displayed, as well as a Revoke action button |
| When | I request to revoke the schema by clicking on "Revoke" button |
| and | I confirm the action in the popup by clicking on 'confirm' button (mockup below)  |
| and | the UI calls PATCH /schemas/{schemaName} and request body {"status": "REVOKED"}  |
| and | the call returns with 406 Not acceptable |
| Then | Error notification showing the detail of the error message |
| and | "Status" of the schema is not updated with REVOKED value in the schema list |

| | |
| --- | --- |
| Given | I am logged into the UI of the Governance Authority with a user account that has the GA_SCHEMA_ADMIN role |
| and | the list of schemas is displayed, as well as a Revoke action button |
| When | I request to revoke the schema by clicking on "Revoke" button |
| and | I confirm the action in the popup by clicking on 'confirm' button (mockup below)  |
| and | the UI calls PATCH /schemas/{schemaName} and request body {"status": "REVOKED"}  |
| and | the call returns with 500 Internal server error |
| Then | Error notification showing the detail of the error message |
| and | "Status" of the schema is not updated with REVOKED value in the schema list |

#### Technical details:

| |
| --- |
| Revoke button should be available only for schemas which have status: PUBLISHED and should be hidden from the list of actions for REVOKED status |
| The UI shows confirmation popup on Revoke button click (mockup is below) |
| After clicking on Cancel button, the popup should be closed and revocation process should be stopped |
| After clicking on Revoke button: UI calls SMS API revocation method and waits for the response |
| The API endpoint for revoking a schema is PATCH /schemas/{schemaName} and request body {"status": "REVOKED"} Implemented in: \[REDACTED\]  |
| Successful revocation returns a 200 OK response with the updated schema details |
| The UI updates schema status on the schema list to reflect the new status of the schema |
| Implement proper error handling for API failures or unauthorized access and use the 'detail' parameter of the response |
| The UI should adhere to the design principles: \[REDACTED\]  |

### Mockups:

Figma link: \[https://www.figma.com/design/Y2fWImqAY9iBpouebp41Dh/schema-managment?node-id=55-20841&t=gc2S95JVZCOKrP96-0\]

*\[image: image-2025-10-30-19-11-57-908.png\]         \[image: image-2025-10-30-19-18-01-179.png\]*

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

- 🔗 [SIMPL-12886 - Governance Authority – revoking a schema via UI and API](../README.md) (Epic)

