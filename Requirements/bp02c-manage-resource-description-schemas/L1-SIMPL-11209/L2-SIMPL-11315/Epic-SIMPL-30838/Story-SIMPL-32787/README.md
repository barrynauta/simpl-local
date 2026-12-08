<!--
key: SIMPL-32787
type: Story
summary: "[ENHANCE][UI] - Governance Authority - retrieving metadata for all versions of a schema via UI"
status: DevTeam PBI is ready for Implementation check
priority: Critical
to_integrate: "Yes"
components: [Schema Management]
parents: [SIMPL-30838]
created: 2026-09-08
updated: 2026-12-01
-->

# SIMPL-32787 - [ENHANCE][UI] - Governance Authority - retrieving metadata for all versions of a schema via UI

> **Trace:** [BP02C · SIMPL-18787](../../../../README.md) (L0) › [SIMPL-11209](../../../README.md) (L1) › [SIMPL-11315](../../README.md) (L2) › [SIMPL-30838](../README.md) (Epic) › SIMPL-32787 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Governance Authority,

**I want** to view all the versions of a specific schema on a dedicated page,

**so that** I can review their history, compare changes, and download specific versions.

##### Acceptance Criteria:

- **Given** I am logged into the governance management portal with an authorized user account,
- **And** I have navigated to the details page for a specific schema (e.g., "Application resource schema") with given schemaType (default value RESOURCE)
- **When** the schema versions page loads,
- **Then** the UI shall call the backend `GET /schemas/{schemaName}/versions` endpoint to retrieve all versions for that schema.
- **And** the UI shall display a table listing each version with its **Version** number, **Status**, **SchemaType, ResourceType, Creation Date**, **Creator**, and **Latest Change** (changelog).
- **And** the table shall be sortable by columns like **Version** and **Creation Date**.

**Technical Documentation:**

- use backend GET /schemas/{schemaName}/versions. Optional the filter schemaType=RESOURCE can be set.
- enhance existing solution by adding new attribute schematype to distinguish RESOURCE for already implemented solution and "SEARCH" for Federated Search schemas. Ensure by explicitely setting filter for schemaType = RESOURCE for existing test cases they still work.
- \[REDACTED\]
- Link to design: \[https://www.figma.com/design/Y2fWImqAY9iBpouebp41Dh/schema-managment\]

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-30838 - Governance Authority - retrieving schemas and their versions via UI and API \[Extension\]](../README.md) (Epic)

