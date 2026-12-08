<!--
key: SIMPL-13365
type: Story
summary: Governance Authority - retrieving details of a schema version via a UI
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
components: [Schema Management]
parents: [SIMPL-12881]
created: 2025-05-15
updated: 2026-12-01
-->

# SIMPL-13365 - Governance Authority - retrieving details of a schema version via a UI

> **Trace:** [BP02C · SIMPL-18787](../../../../README.md) (L0) › [SIMPL-11209](../../../README.md) (L1) › [SIMPL-11315](../../README.md) (L2) › [SIMPL-12881](../README.md) (Epic) › SIMPL-13365 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Governance Authority User,

**I want to** download the file for any schema version from schema versions list page in the UI,

**so that** I can inspect its contents offline or use it in my local tools.

**Acceptance Criteria:**

- **Given** I am an authenticated Governance Authority user with a `GA_SCHEMA_VIEWER` or `GA_SCHEMA_ADMIN` role
- **And** I view the schema versions list page,
- **And** a specific version of a schema (e.g. 1),
- **And** download action is available for this version of the schema,
- **When** I request to download the content of this specific version of the schema,
- **Then** my browser downloads the file of the specific schema definition (e.g. 1)
- **And** Simpl provides a success message on the schema versions list page.

Negative scenario:

- **Given** I am an authenticated Governance Authority user with a `GA_SCHEMA_VIEWER` or `GA_SCHEMA_ADMIN` role
- **And** I view the schema versions list page,
- **And** a specific version of a schema (e.g. 1),
- **And** download action is available for this version of the schema,
- **And** I request to download the content of this specific version of the schema,
- **When** an error occurs during the download of the schema file,
- **Then** Simpl provides an error message on the schema versions list page.

The relevant API implementation with authorization and authentication scenario can be found here:

\[REDACTED\]

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-12881 - Governance Authority - retrieving details of a schema via UI and API](../README.md) (Epic)

