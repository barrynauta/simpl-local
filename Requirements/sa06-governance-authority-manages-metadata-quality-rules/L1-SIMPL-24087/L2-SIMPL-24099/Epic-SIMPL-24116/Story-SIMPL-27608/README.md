<!--
key: SIMPL-27608
type: Story
summary: "[API] Governance Authority create and manage Metadata Quality Governance Rules"
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "No"
parents: [SIMPL-24116]
created: 2026-05-15
updated: 2026-12-01
-->

# SIMPL-27608 - [API] Governance Authority create and manage Metadata Quality Governance Rules

> **Trace:** [SA06 · SIMPL-22696](../../../../README.md) (L0) › [SIMPL-24087](../../../README.md) (L1) › [SIMPL-24099](../../README.md) (L2) › [SIMPL-24116](../README.md) (Epic) › SIMPL-27608 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **No**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Governance Authority End User,

**I want to** upload a Metadata Quality Profile as one semantic (RDF) document via the Schema Manager via API,

**so that** all governance rule definitions (classifications, score ranges, thresholds, and dimensions with weights) are applied together from a single source.

##### Acceptance Criteria

##### AC1 - Authorization failure case

**Given** I am not authorized to manage metadata quality governance

**When** I attempt to upload a Metadata Quality Profile document

**Then** Simpl-Open returns an authorization error (error code 403 "User does not have proper role.").

##### AC2 - Single semantic document contains all governance definitions

**Given** I upload a syntactically and semantically valid Metadata Quality Profile document

**When** Schema Manager processes the document

**Then** classifications, score ranges, thresholds, and dimensions with weights are read from that single semantic document

**And** the complete governance rule set is persisted in the active Metadata Quality Profile.

##### AC3 - Upload failure case (syntax only)

**Given** I upload a document that is not valid RDF syntax

**When** Schema Manager processes the document

**Then** the upload is rejected

**And** Schema Manager returns an error with a non-sensitive code and a description identifying the syntax issue.

##### AC4 - Single semantic document contains all governance definitions (failure case)

**Given** I upload a syntactically valid RDF document

**And** the document does not conform with the vocabulary for Metadata Quality Profile

**When** Schema Manager processes the document

**Then** the upload is rejected

**And** Schema Manager returns an error with a non-sensitive code and a description identifying the issue.

##### AC5 - Duplicate MQP Name (failure case)

**Given** I upload a syntactically valid RDF document

**And** the there is already an MQP with the same name stored

**When** Schema Manager processes the document

**Then** the upload is rejected

**And** Schema Manager returns an error with a non-sensitive code and a description identifying the issue.

###### Context

Link to the open API [https://code.europa.eu/simpl/simpl-open/development/gaia-x-edc/simpl-schema-manager/-/blob/main/openapi/schema_openapi.yaml?ref_type=heads](https://code.europa.eu/simpl/simpl-open/development/gaia-x-edc/simpl-schema-manager/-/blob/5ff38a50c87ba4424804b7e7ed1c116d4a8b6ed0/openapi/tier1-gateway/t1-schema-openapi.yaml)

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24116 - The Governance Authority creates a metadata quality governance rule via the UI and API](../README.md) (Epic)

