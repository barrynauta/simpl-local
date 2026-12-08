<!--
key: SIMPL-36424
type: Story
summary: Provider publishes a resource description using a DCAT-AP schema
status: PBI Defined
priority: Low
to_integrate: "Yes"
parents: [SIMPL-36368]
created: 2026-11-10
updated: 2026-12-01
-->

# SIMPL-36424 - Provider publishes a resource description using a DCAT-AP schema

> **Trace:** [BP02C · SIMPL-18787](../../../../README.md) (L0) › [SIMPL-36389](../../../README.md) (L1) › [SIMPL-36390](../../README.md) (L2) › [SIMPL-36368](../README.md) (Epic) › SIMPL-36424 (Story)
>
> **Story** · ⚪ **Planned** · To Integrate: **Yes**

<!-- field: description -->
## Description

**As a** Provider,

**I want to** create and submit a resource description for one of the resource types using the default DCAT-AP schema for that resource type

**so that** the description can be validated and published with the metadata needed for discovery and Simpl-Open operations.

#### Acceptance Criteria

##### AC1 - Default DCAT-AP schema-guided authoring

**Given** I select data, application, or infrastructure as the resource type,

**when** I create a description using the corresponding default Simpl-Open DCAT-AP schema,

**then** the form displays the properties defined by that schema,

**and** it marks mandatory DCAT-AP properties as required and recommended DCAT-AP properties as optional.

##### AC2 - Publish a valid description using the default DCAT-AP schema

**Given** I have completed the mandatory properties and provided values that satisfy the selected resource type's default DCAT-AP schema,

**when** I submit the description for publication,

**then** validation against that schema succeeds and the description is published.

##### AC3 - Reject a description that violates the default DCAT-AP schema

**Given** my description violates a constraint in the selected resource type's default DCAT-AP schema or its resource address fails validation,

**when** I submit it,

**then** it is not published and I receive validation feedback identifying the failed DCAT-AP schema constraint or resource-address validation.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-36368 - DCAT-AP conformant baseline schemas for data, application and infrastructure resources](../README.md) (Epic)

