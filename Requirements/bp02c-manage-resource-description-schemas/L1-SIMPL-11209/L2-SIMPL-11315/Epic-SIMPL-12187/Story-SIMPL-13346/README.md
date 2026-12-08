<!--
key: SIMPL-13346
type: Story
summary: Governance Authority - retrieving metadata for all versions of a schema via UI
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
components: [Schema Management]
parents: [SIMPL-12187]
created: 2025-05-15
updated: 2026-12-01
-->

# SIMPL-13346 - Governance Authority - retrieving metadata for all versions of a schema via UI

> **Trace:** [BP02C · SIMPL-18787](../../../../README.md) (L0) › [SIMPL-11209](../../../README.md) (L1) › [SIMPL-11315](../../README.md) (L2) › [SIMPL-12187](../README.md) (Epic) › SIMPL-13346 (Story)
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
- **And** I have navigated to the details page for a specific schema (e.g., "Application resource schema").
- **When** the schema versions page loads,
- **Then** the UI shall call the backend `GET /schemas/{schemaName}/versions` endpoint to retrieve all versions for that schema.
- **And** the UI shall display a table listing each version with its **Version** number, **Status**, **Creation Date**, **Creator**, and **Latest Change** (changelog).
- **And** the table shall be sortable by columns like **Version** and **Creation Date**.

**Technical Documentation:**

- \[REDACTED\]
- Link to design: \[https://www.figma.com/design/Y2fWImqAY9iBpouebp41Dh/schema-managment\]

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-12187 - Governance Authority - retrieving schemas and their versions via UI and API](../README.md) (Epic)

