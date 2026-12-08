<!--
key: SIMPL-36427
type: Story
summary: Consumer finds and consumes DCAT-AP resource descriptions
status: PBI Defined
priority: Low
to_integrate: "Yes"
parents: [SIMPL-36368]
created: 2026-11-10
updated: 2026-12-01
-->

# SIMPL-36427 - Consumer finds and consumes DCAT-AP resource descriptions

> **Trace:** [BP02C · SIMPL-18787](../../../../README.md) (L0) › [SIMPL-36389](../../../README.md) (L1) › [SIMPL-36390](../../README.md) (L2) › [SIMPL-36368](../README.md) (Epic) › SIMPL-36427 (Story)
>
> **Story** · ⚪ **Planned** · To Integrate: **Yes**

<!-- field: description -->
## Description

**As a** Consumer,

**I want to** find and consult published DCAT-AP resource descriptions, establish a usage contract, and consume the selected resource,

**so that I** can access resources that meet my needs under the applicable policies.

#### Acceptance Criteria

##### AC1 - Find a resource

**Given** a published DCAT-AP resource description is discoverable to me,

**when** I search the catalogue using a term present in its title, description, or keywords,

**then** the matching result is displayed with its resource type.

##### AC2 - Consult metadata

**Given** I open a catalogue result,

**when** the details of resouce description with a DCAT-AP schema are displayed,

**then** I can see its title, description, language, keywords, and its data distribution access details or service endpoint, as applicable to the resource type.

##### AC3 - Find legacy descriptions

**Given** a description was published under an existing schema,

**when** I search for it in the catalogue or open its existing catalogue entry,

**then** the catalogue returns the description and displays its previously published metadata without requiring its content to be migrated.

##### AC4 - Establish a contract

**Given** I can discover a DCAT-AP resource and meet its applicable access and usage policy requirements,

**when** I confirm a contract request for that resource,

**then** the resulting contract reaches the established state.

##### AC5 - Consume the contracted resource

**Given** an established contract authorizes me to use a DCAT-AP resource,

**when** I request consumption of that resource,

**then** the consumption workflow gives me access to the data, application, or infrastructure resource described by the published metadata, subject to the contract's usage policies.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-36368 - DCAT-AP conformant baseline schemas for data, application and infrastructure resources](../README.md) (Epic)

