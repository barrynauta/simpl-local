<!--
key: SIMPL-20530
type: Story
summary: "[UI] Governance Authority changes the status of a schema via UI"
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
components: [Schema Management]
parents: [SIMPL-12891]
created: 2025-11-10
updated: 2026-12-01
-->

# SIMPL-20530 - [UI] Governance Authority changes the status of a schema via UI

> **Trace:** [BP02C · SIMPL-18787](../../../../README.md) (L0) › [SIMPL-11269](../../../README.md) (L1) › [SIMPL-11328](../../README.md) (L2) › [SIMPL-12891](../README.md) (Epic) › SIMPL-20530 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

### Storycard:

| | |
| --- | --- |
| As | Governance Authority user authorised to manage schemas |
| I want | to change the status of a validated schema to REVOKED or to PUBLISHED via UI |
| so that | the schema can be used (PUBLISHED) or can not be used (REVOKED) for publication of new resource descriptions |

### Acceptance criteria:

| Scenario | The Governance Authority changes the status of a schema to REVOKED via the UI |
| --- | --- |
| Given | I am logged into the UI of the Governance Authority with a user account that has the GA_SCHEMA_ADMIN role |
| and | the list of schemas is displayed |
| and | a schema status is PUBLISHED with an action button 'Revoke' |
| When | I click on 'Revoke' button |
| and | the UI calls PATCH method implemented in \[REDACTED\] with REVOKED state in the body |
| and | the call is successful |
| Then | Success notification message shows: "Schema state changed." |
| and | "Status" is updated to REVOKED in the schema list |

| Scenario | The Governance Authority changes the status of a schema to PUBLISHED via the UI |
| --- | --- |
| Given | I am logged into the UI of the Governance Authority with a user account that has the GA_SCHEMA_ADMIN role |
| and | the list of schemas is displayed |
| and | a schema status is REVOKED with an action button 'Publish' |
| and | no other schema is in PUBLISHED state for the same resource type |
| When | I click on 'Publish' button |
| and | the UI calls PATCH method implemented in \[REDACTED\] with PUBLISH state in the body |
| and | the call is successful |
| Then | Success notification message shows: "Schema state changed." |
| and | "Status" is updated to REVOKED in the schema list |

####

#### Negative scenario:

| | |
| --- | --- |
| Given | I am logged into the UI of the Governance Authority with a user account that has the GA_SCHEMA_ADMIN role |
| and | the list of schemas is displayed |
| and | a schema status is REVOKED with an action button 'Publish' |
| and | another schema is in PUBLISHED state for the same resource type |
| When | I click on 'Publish' button |
| and | the UI calls PATCH method implemented in \[REDACTED\] with PUBLISH state in the body |
| and | the response is '409 Conflict' HTTP status |
| Then | Error notification showing: "Another schema is in PUBLISHED state for the resource type." |
| and | "Status" is not updated to REVOKED in the schema list |

| | |
| --- | --- |
| Given | I am logged into the UI of the Governance Authority with a user account that has the GA_SCHEMA_ADMIN role |
| and | the list of schemas is displayed |
| and | a schema status is REVOKED with an action button 'Publish' |
| and | no other schema is in PUBLISHED state for the same resource type |
| When | I click on 'Publish' button |
| and | the UI calls PATCH method implemented in \[REDACTED\] with PUBLISH state in the body |
| and | the call returns with an error (e.g., `Bad Request` or 404 Not found) |
| Then |  the UI shall remain on the form and display a user-friendly message explaining the reason for the failure |
| and | "Status" remains REVOKED in the schema list |

### Technical details:

| |
| --- |
| The UI should integrate with the Schema Management Service (SMS) API |
| The UI shows "Publish" button in the action list only for schemas which are in REVOKED status |
| The UI shows "Revoke" button in the action list only for schemas which are in PUBLISHED status |
| API definition task: \[REDACTED\]  |
| After clicking on "Publish" button the UI should call PATCH method implemented in \[REDACTED\] |
| Only users with GA_SCHEMA_ADMIN can perform this action |
| The UI updates schema list to status PUBLISHED in the "Status" column and show notification message: "Schema "{schema_name}" published successfully!" |
| Implement proper error handling for API failures or unauthorized access with error messages |
| The UI should adhere to the design principles: \[REDACTED\]  |
| Note: a new version does not have its own status - it inherits the status of the schema concept |

### Mockups:

Figma link: \[https://www.figma.com/design/Y2fWImqAY9iBpouebp41Dh/schema-managment?node-id=64-9997&t=77wHmEKXgL5EtANT-0\]

*\[image: image-2025-11-10-19-40-42-383.png\]*

### Additional notes

| |
| --- |
| \[REDACTED\]  |
| \[REDACTED\]  |
| \[REDACTED\]  |
| \[REDACTED\]  |
| \[REDACTED\]  |
| \[REDACTED\]  |
| \[REDACTED\]  |

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-12891 - Governance Authority - publishing a validated schema](../README.md) (Epic)

