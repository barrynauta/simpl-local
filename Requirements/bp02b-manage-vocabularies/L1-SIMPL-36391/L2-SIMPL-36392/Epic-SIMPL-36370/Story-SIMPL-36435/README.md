<!--
key: SIMPL-36435
type: Story
summary: Default DCAT-AP vocabularies are available after deployment
status: PBI Defined
priority: Low
to_integrate: "Yes"
components: [Vocabulary Management]
parents: [SIMPL-36370]
created: 2026-11-10
updated: 2026-12-01
-->

# SIMPL-36435 - Default DCAT-AP vocabularies are available after deployment

> **Trace:** [BP02B · SIMPL-18786](../../../../README.md) (L0) › [SIMPL-36391](../../../README.md) (L1) › [SIMPL-36392](../../README.md) (L2) › [SIMPL-36370](../README.md) (Epic) › SIMPL-36435 (Story)
>
> **Story** · ⚪ **Planned** · To Integrate: **Yes**

<!-- field: description -->
## Description

**As a** Governance Authority Deployer,

**I want** Vocabulary Manager to load the bundled DCAT, DCAT-AP, and Dublin Core Terms vocabularies at startup as external vocabularies,

**so that** Schema Manager can validate schemas against their imported terms without relying on unresolved-external warnings.

#### Acceptance Criteria

##### AC1 - Load the default vocabulary bundle

**Given** the Vocabulary Manager deployment includes a `.ttl` file and matching `.json` metadata manifest for DCAT (`[http://www.w3.org/ns/dcat#]`), DCAT-AP (`[http://data.europa.eu/r5r/]`), and Dublin Core Terms (`[http://purl.org/dc/terms/]`),

**when** Vocabulary Manager starts and its Fuseki storage is ready,

**then** each vocabulary is registered under its specified namespace, its content can be retrieved via the ID from the manifest using the **GET** [/external-vocabularies/{name}](https://code.europa.eu/-/sandbox/swagger#/External%20vocabulary%20management/getExternalVocabulary) endpoint, and startup initialization is not complete until all three lookups succeed.

##### AC2 - Load defaults idempotently

**Given** one or more default namespaces are already registered,

**when** Vocabulary Manager restarts or is redeployed with the same bundle,

**then** it creates no duplicate entries and does not overwrite the existing entries' content or metadata (to be validated via the ID from the manifest using the **GET** [/external-vocabularies/{name}](https://code.europa.eu/-/sandbox/swagger#/External%20vocabulary%20management/getExternalVocabulary) endpoint).

##### AC3 - Reject invalid bundled content

**Given** a bundled vocabulary file is empty, cannot be parsed as Turtle, the JSON-manifest is missing or invalid

**when** startup initialization processes that vocabulary,

**then** it is not registered or made available by namespace, and the failure identifies the vocabulary and validation reason in the startup logs

**and** the startup of the vocabulary continues

#### Technical Details

- Implement the startup loading in `vocabulary-manager-be`; add a packaged defaults folder containing one `.ttl` file and matching `.json` metadata manifest for each vocabulary. Each manifest identifies the vocabulary name and exact namespace URI, and provides any required aliases, description, or source URI.
- Register each item as an external vocabulary so its original namespace is preserved and its Turtle content is retrievable by namespace. Reuse Vocabulary Manager's validation and external-vocabulary persistence flow; do not seed Fuseki directly with a SPARQL script, because that bypasses the service-layer validation and transaction workflow.
- Run loading after Fuseki storage is ready. Make initialization safe to repeat and avoid replacing an already registered namespace's content or metadata when the packaged bundle is unchanged.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-36370 - Automatic loading of the default vocabularies into Vocabulary Manager at startup](../README.md) (Epic)

