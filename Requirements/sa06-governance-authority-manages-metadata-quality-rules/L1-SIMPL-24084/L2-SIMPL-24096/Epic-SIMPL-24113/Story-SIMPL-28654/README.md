<!--
key: SIMPL-28654
type: Story
summary: "[API] Governance Authority create and manage metadata quality rules as dqv:Metric"
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "No"
parents: [SIMPL-24113]
created: 2026-06-09
updated: 2026-12-01
-->

# SIMPL-28654 - [API] Governance Authority create and manage metadata quality rules as dqv:Metric

> **Trace:** [SA06 · SIMPL-22696](../../../../README.md) (L0) › [SIMPL-24084](../../../README.md) (L1) › [SIMPL-24096](../../README.md) (L2) › [SIMPL-24113](../README.md) (Epic) › SIMPL-28654 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **No**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Governance Authority End User,

**I want to** upload a Metadata Quality Profile as a semantic (RDF) document via the Schema Manager either via API,

**so that** the profile containing all quality rules (dqv:Metric) available for quality evaluation.

##### Acceptance Criteria

##### AC1 – Upload a Metadata Quality Profile document

**Given** I am authenticated as a Governance Authority with metadata quality governance permissions

**And** the quality vocabulary is available in Schema Manager

**When** I upload a valid Metadata Quality Profile RDF document via the Schema Manager API

**Then** the profile is stored and set as active

**And** all dqv:Metric instances in the document are recognized as quality rules, each linked to their declared dimension.

##### AC2 – Upload a Metadata Quality Profile document (failure case)

**Given** I upload a document that is not valid RDF or does not conform to the expected Metadata Quality Profile structure

**When** the Schema Manager processes the document

**Then** the upload is rejected

**And** Schema Manager returns an error with a non-sensitive code and a description identifying the structural issue.

##### AC3 – Upload a Metadata Quality Profile document containing rules linked to dimensions and weight

**Given** I am authenticated as a Governance Authority with metadata quality governance permissions

**And** a Metadata Quality Profile RDF document where each quality rule is linked to a dimension and weight

**When** I upload this Metadata Quality Profile RDF document using the Schema Manager

**Then** it is validated against the metadata quality vocabulary

**And** it is stored and set as active

##### AC4 – Upload a Metadata Quality Profile document containing rules linked to dimensions and weight (failure case)

**Given** I am authenticated as a Governance Authority with metadata quality governance permissions

**And** a Metadata Quality Profile RDF document where at least one quality rule is not linked to a dimension or weight

**When** I upload this Metadata Quality Profile RDF document using the Schema Manager

**Then** it is validated against the metadata quality vocabulary

**And** Schema Manager returns an error with a non-sensitive code and a description identifying the structural issue.

**Note:**

Functionality implemented as part of SIMPL-27608 - however we need a testcase for this specific scenario

###### Context

Link to the open API [https://code.europa.eu/simpl/simpl-open/development/gaia-x-edc/simpl-schema-manager/-/blob/main/openapi/schema_openapi.yaml?ref_type=heads](https://code.europa.eu/simpl/simpl-open/development/gaia-x-edc/simpl-schema-manager/-/blob/5ff38a50c87ba4424804b7e7ed1c116d4a8b6ed0/openapi/tier1-gateway/t1-schema-openapi.yaml)

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24113 - The Governance Authority defines the logic of a new metadata quality rule via the UI and API](../README.md) (Epic)

