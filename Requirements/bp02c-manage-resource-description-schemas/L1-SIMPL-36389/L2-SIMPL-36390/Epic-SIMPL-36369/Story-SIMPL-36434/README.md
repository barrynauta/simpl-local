<!--
key: SIMPL-36434
type: Story
summary: Default resource description schemas are available after deployment
status: PBI Defined
priority: Low
parents: [SIMPL-36369]
created: 2026-11-10
updated: 2026-12-04
-->

# SIMPL-36434 - Default resource description schemas are available after deployment

> **Trace:** [BP02C · SIMPL-18787](../../../../README.md) (L0) › [SIMPL-36389](../../../README.md) (L1) › [SIMPL-36390](../../README.md) (L2) › [SIMPL-36369](../README.md) (Epic) › SIMPL-36434 (Story)
>
> **Story** · ⚪ **Planned**

<!-- field: description -->
## Description

**As a** Governance Authority deploying a data space,

**I want** the default schemas for data, application, and infrastructure resource descriptions to be added when they are missing,

**so that** Providers can create those descriptions without a manual first-time schema upload.

#### Acceptance Criteria

##### AC1 - Add defaults when none exist

**Given** Schema Manager contains no schema for data, application, or infrastructure and the packaged defaults include one for each type,

**when** Schema Manager starts and runs default initialization,

**then** it creates and validates one default for each type, publishes all three, and lists each under its matching resource type for Providers to use when creating resource descriptions.

##### AC2 - Preserve existing schemas

**Given** Schema Manager contains a custom published schema for one of the resource types

**when** Schema Manager starts and runs default initialization,

**then** the default schema for the resource type is not loaded

**and** the custom schema remains published

##### AC3 - Preserve existing revoked schemas

**Given** Schema Manager contains revoked published schema for one of the resource types

**when** Schema Manager starts and runs default initialization,

**then** the default schema for the resource type is not loaded

**and** the revoked schema remains revoked

##### AC4 - Reject invalid defaults

**Given** a packaged default for a supported resource type is invalid (syntax errors in schema, missing or misformed fields in manifest)

**when** default initialization attempts to add it,

**then** that schema is not published

**and** the failure is reported with the resource type and validation result

**and** the schema manager continues the startup

##### AC5 - Make startup repeatable

**Given** default initialization has already published the defaults,

**when** Schema Manager restarts and runs initialization again,

**then** exactly one default remains for each seeded resource type and each default's content, metadata, version, and status are unchanged.

#### Technical Details

- Implement default seeding in `schema-manager-be` with a Spring startup initializer that runs after Fuseki is ready. [{{SchemaController.createSchema}}](https://code.europa.eu/simpl/simpl-open/data/semantics-and-vocabulary/schema-management/schema-manager/schema-manager-be/-/blob/develop/src/main/java/eu/europa/ec/simpl/controller/SchemaController.java) and [{{SchemaServiceImpl.createSchema}}](https://code.europa.eu/simpl/simpl-open/data/semantics-and-vocabulary/schema-management/schema-manager/schema-manager-be/-/blob/develop/src/main/java/eu/europa/ec/simpl/service/SchemaServiceImpl.java) already provide the resource-schema create lifecycle, including Turtle parsing, semantic and SHACL validation, initial version assignment, publication, and normal schema-change notifications.
- Add a packaged defaults folder to `schema-manager-be` containing one `.ttl` schema file and one matching `.json` metadata manifest for each default (`DataSchema`, `ApplicationSchema`, `InfraSchema`). The initializer reads `name`, `title`, `description`, and `resourceType` from each JSON manifest and passes them with the paired `.ttl` file to `SchemaService.createSchema`; the `.ttl` file supplies the schema content. Do not pass a manifest `version` as creation metadata; Schema Manager assigns the initial version through its normal create flow.
- Before creating a default, call [{{SchemaCategoryRepository.existsByResourceType}}](https://code.europa.eu/simpl/simpl-open/data/semantics-and-vocabulary/schema-management/schema-manager/schema-manager-be/-/blob/develop/src/main/java/eu/europa/ec/simpl/repository/SchemaCategoryRepository.java) for `SchemaType.RESOURCE`. This checks for an existing schema across lifecycle statuses; do not use only the published-schema check, because an intentionally revoked schema must not be silently restored.
- For a missing type, invoke `SchemaService.createSchema` with the schema content, name, title, description, resource type, and `SchemaType.RESOURCE`. Let the existing create flow validate and publish the schema; do not write directly to Fuseki or add a separate upload path.
- Make initialization idempotent across restarts and multiple Schema Manager replicas. Serialize the existence check and creation, or handle a concurrent create by rechecking resource-type existence; never overwrite a custom or revoked schema. If validation fails, do not expose the default and report the failed resource type and validation result.
- Add an init container to the Schema Manager deployment that waits until Vocabulary Manager container is ready

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-36369 - Automatic addition of missing default schemas at startup](../README.md) (Epic)

