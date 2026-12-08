<!--
key: SIMPL-28648
type: Story
summary: "[UI] Governance Authority create and manage Metadata Quality Governance Rules"
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
parents: [SIMPL-24116]
created: 2026-06-09
updated: 2026-12-01
-->

# SIMPL-28648 - [UI] Governance Authority create and manage Metadata Quality Governance Rules

> **Trace:** [SA06 · SIMPL-22696](../../../../README.md) (L0) › [SIMPL-24087](../../../README.md) (L1) › [SIMPL-24099](../../README.md) (L2) › [SIMPL-24116](../README.md) (Epic) › SIMPL-28648 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Governance Authority End User,

**I want to** upload a Metadata Quality Profile as one semantic (RDF) document via the Schema Manager via UI,

**so that** all governance rule definitions (classifications, score ranges, thresholds, and dimensions with weights) are applied together from a single source.

##### Acceptance Criteria

##### AC1 - Upload-only governance configuration

**Given** I am authenticated as a Governance Authority End User

**When** I navigate to the Metadata Quality Profile section in the Schema Manager UI

**Then** I can upload a Metadata Quality Profile document

##### AC2 - Authorization failure case

**Given** I am not authorized to manage metadata quality governance

**When** I attempt to upload a Metadata Quality Profile document

**Then** Simpl-Open returns an authorization error during the login (Invalid username or password)

##### AC3 - Single semantic document contains all governance definitions

**Given** I upload a syntactically and semantically valid Metadata Quality Profile document

**When** Schema Manager processes the document

**Then** classifications, score ranges, thresholds, and dimensions with weights are read from that single semantic document

**And** the complete governance rule set is persisted in the active Metadata Quality Profile

**And** the Schema Manager UI shows a success message

##### AC4 - Upload failure case (syntax only)

**Given** I upload a document that is not valid RDF syntax

**When** Schema Manager processes the document

**Then** the upload is rejected

**And** Schema Manager returns an error with a non-sensitive code and a description identifying the syntax issue (Error Code 415 with details)

**And** the file is available for the end user to be corrected and uploaded again

##### AC5 - Single semantic document contains all governance definitions (failure case)

**Given** I upload a syntactically valid RDF document

**And** the document does not conform with the vocabulary for Metadata Quality Profile

**When** Schema Manager processes the document

**Then** the upload is rejected

**And** Schema Manager returns an error with a non-sensitive code and a description identifying the issue. (Error Code 400 with list of issues)

###### Context

Link to the open API \[https://code.europa.eu/simpl/simpl-open/development/gaia-x-edc/simpl-schema-manager/-/blob/main/openapi/schema_openapi.yaml?ref_type=heads\]

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24116 - The Governance Authority creates a metadata quality governance rule via the UI and API](../README.md) (Epic)

