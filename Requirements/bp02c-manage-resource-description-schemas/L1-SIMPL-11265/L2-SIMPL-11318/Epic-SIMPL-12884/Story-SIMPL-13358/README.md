<!--
key: SIMPL-13358
type: Story
summary: "Governance Authority – providing details of a new version of an existing schema via UI"
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
components: [Schema Management]
parents: [SIMPL-12884]
created: 2025-05-15
updated: 2026-12-01
-->

# SIMPL-13358 - Governance Authority – providing details of a new version of an existing schema via UI

> **Trace:** [BP02C · SIMPL-18787](../../../../README.md) (L0) › [SIMPL-11265](../../../README.md) (L1) › [SIMPL-11318](../../README.md) (L2) › [SIMPL-12884](../README.md) (Epic) › SIMPL-13358 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Governance Authority user,

**I want to** provide the details for a new version of an existing schema through UI,

**so that** I can create a new schema version with new content while preserving its history.

##### Acceptance Criteria

###### Positive Scenario: Successfully creating a new version

- **Given** I am a logged-in user with the `governance-admin` role.
- **And** I am viewing the details page for a specific schema.
- **When** I initiate the "Create New Version" action (e.g., by clicking a button).
- **And** I fill in all required fields in the form, including a valid SemVer version string (e.g., "1.3.0") and a changelog message.
- **And** I upload a valid schema definition file (e.g., a `.ttl` file).
- **And** I submit the form.
- **Then** the UI shall send a `POST` request to the `/schemas/{schemaName}/versions` endpoint with the form data as `multipart/form-data`.
- **And** the service shall respond with a `201 Created` HTTP status.
- **And** I should be redirected back to the schema's detail page, where the newly created version is now visible in the version list.

###### Negative Scenario: Front-end validation failure

- **Given** I am on the "Create New Version" form.
- **When** I enter a version string that does not conform to Semantic Versioning (e.g., "1.3"), or leave the changelog blank, or do not upload a file.
- **Then** the UI shall display clear, inline validation error messages next to the corresponding fields.
- **And** the form submission button shall be disabled until all validation errors are corrected.

###### Negative Scenario: API returns an error

- **Given** I have submitted the "Create New Version" form with valid inputs.
- **When** the API responds with an error, such as `400 Bad Request` (e.g., for an invalid SHACL file) or `409 Conflict` (if the version number already exists).
- **Then** I should remain on the form.
- **And** the UI shall display a clear, user-friendly error message at the top of the form explaining the specific reason for the failure (e.g., "The uploaded schema file is invalid" or "Version 1.3.0 already exists for this schema").

Technical Info:

- figma designs: \[https://www.figma.com/design/Y2fWImqAY9iBpouebp41Dh/schema-managment?node-id=0-1&p=f\]
- please note the designs don't contain the button for the "Create New Version", follow the schema list design and add a button to the top left
- API information can be found here: \[https://code.europa.eu/simpl/simpl-open/development/gaia-x-edc/simpl-schema-manager/-/blob/main/openapi/schema_openapi.yaml?ref_type=heads\]
- Field information: \[REDACTED\]

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-12884 - Governance Authority – providing details of a new version of an existing resource description schema via UI and API](../README.md) (Epic)

