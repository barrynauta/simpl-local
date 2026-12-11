<!--
key: SIMPL-36368
type: Epic
summary: "DCAT-AP conformant baseline schemas for data, application and infrastructure resources"
status: In Progress
priority: Low
epic_name: "DCAT-AP conformant baseline schemas for data, application and infrastructure resources"
requirement_type: [Functional]
parents: [SIMPL-36390]
children: [SIMPL-36420, SIMPL-36424, SIMPL-36427]
created: 2026-11-09
updated: 2026-12-04
-->

# SIMPL-36368 - DCAT-AP conformant baseline schemas for data, application and infrastructure resources

> **Trace:** [BP02C · SIMPL-18787](../../../README.md) (L0) › [SIMPL-36389](../../README.md) (L1) › [SIMPL-36390](../README.md) (L2) › SIMPL-36368 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **DCAT-AP conformant baseline schemas for data, application and infrastructure resources**

<!-- field: description -->
## Description

**As** a Governance Authority,

**I want** Simpl-Open to provide a DCAT-AP conformant default schema for each supported resource type,

**so that** Providers can describe resources using a consistent European metadata standard while the platform retains the information it needs to operate.

#### Acceptance criteria

##### 1. Creation of DCAT-AP Resource Description

**Given** I am a Provider

**When** I initiate the creation of a Resource Description

**And** I select a resource type

**Then** the Simpl-Open DCAT-AP schema for that resource type is available for selection

##### 2. DCAT-AP mandatory and recommended properties

**Given** I am a Provider creating a Resource description through UI

**And** I have selected a resource type

**When** I select the DCAT-AP compatible schema for that resource type

**Then** displayed properties are aligned with the DCAT-AP schema

**And** the properties mandatory in DCAT-AP are identified as being mandatory

**And** the DCAT-AP recommended properties are identified as being optional

##### 3. DCAT-AP validation on Schema upload

**Given** the data, application and infrastructure DCAT-AP schemas are ready for a data space,

**when** a Governance Authority uploads one in the schema manager,

**then** it is validated against the DCAT-AP vocabulary

##### 4. DCAT-AP validation succesfull

**Given** the data, application and infrastructure DCAT-AP schemas are ready for a data space,

**when** a Governance Authority uploads one in the schema manager,

**and** the validation was succesfull

**then** the schema is available for the provider

##### 5. DCAT-AP validation failed

**Given** the data, application and infrastructure DCAT-AP schemas are ready for a data space,

**when** a Governance Authority uploads one in the schema manager,

**and** the validation was not sucessfull

**then** the schema manager fails with an error

##### 6. Validation of SD against DCAT-AP Schema

**Given** a DCAT-AP is available for the selected resource type,

**when** a Provider creates and submits a resource description using it,

**then** the description is checked against that selected DCAT-AP schema.

##### 7. Publication

**Given** a submitted description satisfies its selected DCAT-AP schema,

**when** it is submitted for publication,

**then** it can be published in the catalogue

##### 8. SD Validation fails

**Given** a submitted description does not satisfies its selected DCAT-AP schema

**when** it is submitted,

**then** it is not published and validation feedback is returned.

##### 9. Search on DCAT-AP SD

**Given** a description has been published and is available under the applicable discovery access policies,

**when** a Consumer searches or opens the catalogue results,

**then** the Consumer can find and consult its DCAT-AP metadata.

##### 10. Old SD still working

**Given** resource descriptions were published under existing schemas before the new defaults are introduced,

**when** the new defaults become available,

**then** those descriptions remain unchanged and available under the existing workflows.

##### 11. Contracting on DCAT-AP SD

**Given** a description has been published using a DCAT-AP schema,

**when** a Consumer establishes a usage contract for the resource under the applicable policies,

**then** the contract can be established using the information in the published resource description.

##### 12. Consumption of a resource described by DCAT-AP SD

**Given** a usage contract has been established for a resource described using a DCAT-AP schema,

**when** the Consumer consumes the resource under the applicable access and usage policies,

**then** the Consumer can access or use the resource using the information in the published resource description.

##### 13. Upload of an alternative schema

**Given** a Governance Authority has prepared a resource description schema that is not DCAT-AP compliant,

**and** the schema includes the default Simpl-Open properties and satisfies the other applicable schema validation rules,

**when** the Governance Authority uploads the schema,

**then** it is accepted under the existing schema management and publication rules,

**and** it is not rejected solely because it differs from the default DCAT-AP schemas or omits DCAT-AP properties that are not technically mandatory for Simpl-Open.

##### 14. Extension of a default DCAT-AP schema

**Given** a Governance Authority has extended a default DCAT-AP schema with project-specific properties or constraints,

**and** the extended schema retains the default Simpl-Open properties and satisfies the applicable schema validation rules,

**when** the Governance Authority uploads it as a new schema or a new version of an existing schema,

**then** the extended schema is accepted under the existing schema management and publication rules,

**and** once published, a Provider can create and publish a resource description using the extended schema, including its project-specific properties.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-36390 - Simpl-Open provides DCAT-AP conformant baseline schemas](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-36420 - Governance Authority makes DCAT-AP baseline schemas available](Story-SIMPL-36420/README.md) (Story)
- 🔗 [SIMPL-36424 - Provider publishes a resource description using a DCAT-AP schema](Story-SIMPL-36424/README.md) (Story)
- 🔗 [SIMPL-36427 - Consumer finds and consumes DCAT-AP resource descriptions](Story-SIMPL-36427/README.md) (Story)

