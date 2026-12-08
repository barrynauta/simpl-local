<!--
key: SIMPL-32790
type: Story
summary: "[ENHANCE][UI] - Governance Authority - retrieving a list of all schemas metadata and displaying them in UI"
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
components: [Schema Management]
parents: [SIMPL-30838]
created: 2026-09-08
updated: 2026-12-01
-->

# SIMPL-32790 - [ENHANCE][UI] - Governance Authority - retrieving a list of all schemas metadata and displaying them in UI

> **Trace:** [BP02C · SIMPL-18787](../../../../README.md) (L0) › [SIMPL-11209](../../../README.md) (L1) › [SIMPL-11315](../../README.md) (L2) › [SIMPL-30838](../README.md) (Epic) › SIMPL-32790 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Governance Authority,

**I want** to view a paginated, sortable, and filterable list of all available schemas in the UI,

**so that** I can quickly find a specific schema and see its key properties like status, version, and creator at a glance.

##### Acceptance Criteria

- **Given** I am logged into the schema management with a user account that has a role authorizing schema viewing (e.g., GA_SCHEMA_ADMIN or GA_SCHEMA_VIEWER),
- **And** I have navigated to the "Schemas list" page.
- **When** the schema list page loads,
- **Then** the UI shall call the backend GET /schemas endpoint to retrieve the first page of schemas.
- **And** the UI shall display a table of schema concepts, showing the Schema Name, Title, Description, SchemaType, Resource Type, Latest Version, Status, Creation Date, and Creator for each schema returned.
- **And** the list shall provide controls to sort by key columns like Schema Name and Title.
- **And** the list shall be paginated, with controls to navigate between pages.

- **Given** I am an authorized user viewing the "Schemas list" page,
- **When** I use the filter controls to select a status (e.g., "PUBLISHED") or a resourceType (e.g., "application") or a schemaType (e.g. RESOURCE or SEARCH,
- **Then** the UI shall re-call the GET /schemas endpoint with the appropriate query parameters.
- **And** the list of schemas shall update to show only the results matching the selected filters.

- **Given** I am an authorized user viewing the list of schemas on the "Schemas list" page,
- **When** I click on the name of a schema in the list,
- **Then** I shall be navigated to the details page for that specific schema concept, where all its versions will be listed

Negative scenarios:

- **Given** I am logged into the schema management portal
- **And** I have navigated to the "Schemas list" page
- **When** the UI calls the backend `GET /schemas` endpoint and the call fails for any reason (e.g., a network error, a 5xx server error, or my session is expired)
- ***OR***
- **When** my user account does not have the required `GA_SCHEMA_ADMIN` or `GA_SCHEMA_VIEWER` role
- **Then** the UI shall **not** display the schema list table or its controls (pagination, sorting, filtering).
- **And** the UI shall display a clear, user-friendly error message (e.g., "Could not load schemas. Please try again later." or "You do not have permission to view this page.").
- **And** the page should ideally provide a "Retry" or "Reload" option if the error was temporary.

—

- **Given** I am an authorized user on the "Schemas list" page
- **When** the backend returns an empty list of schemas on the initial page load
- ***OR***
- **When** I apply a combination of filters that results in zero matching schemas
- **Then** the UI shall display the table headers (Schema Name, Title, etc.) but the table body will be empty.
- **And** a clear message shall be displayed within the table area indicating that no results were found (e.g., "No schemas found." or "No schemas match the selected filters.").
- **And** all pagination controls shall be disabled or hidden.

**Technical Info**:

- enhance UI dialog with an additional entryfield/selectionbox with twor options "RESOURCE" and "SEARCH" for schemaType with default value "RESOURCE"
- enhance existing solution by adding new attribute schematype to distinguish RESOURCE for already implemented solution and "SEARCH" for Federated Search schemas. Ensure by explicitely setting filter for schemaType = RESOURCE for existing test cases they still work.
- \[REDACTED\]
- \[REDACTED\]
- Design: \[https://www.figma.com/design/Y2fWImqAY9iBpouebp41Dh/schema-managment?node-id=0-1&p=f\]

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-30838 - Governance Authority - retrieving schemas and their versions via UI and API \[Extension\]](../README.md) (Epic)

