> **Simpl-Open requirements.** [Requirements index](../README.md) · [PBI Browser](../pbi-browser.md#pbi-browser) · [Traceability Tree](../pbi-browser.md#traceability-tree)

<!--
key: SIMPL-18787
type: L0 Requirement
summary: BP02C - Manage resource description schemas
status: In Progress
priority: Low
published: "Yes"
requirement_type: [Functional]
requirement_version: "1.0"
children: [SIMPL-11209, SIMPL-11264, SIMPL-11265, SIMPL-11267, SIMPL-11268, SIMPL-11269, SIMPL-11271, SIMPL-11275, SIMPL-36389]
created: 2025-09-30
updated: 2026-12-06
-->

# BP02C - Manage resource description schemas

> **Trace:** [Requirements](../README.md) › BP02C · SIMPL-18787 (L0)
>
> **L0 Requirement** · PUBLISHED IN WEB SITE: **Yes** · Requirement Type: **Functional**
>
> **See also:** [Business process description](business-process.md) · [Dynamic view](bp02c-dynamic-view.md)

<!-- field: description -->
## Description

Link BP02C: BP02C - Manage resource description schemas - SIMPL - Confluence

---

<!-- field: linked_page -->
## BP02C - Manage resource description schemas

##### Overview

![BP2C high level view](media/BP02C__BP2C-high-level-view.jpg)

**Resource Description Schema Management** is part of [WIP] BP – 02B – Configuration of Dataspace Governance Authority process. It outlines the management of schemas within a data space, ensuring integrity and consistency of resource descriptions.

A **schema** defines the structure, format, and organization of metadata used to describe resources in a data space catalogue. The schema defines rules for how _Providers_ must create resource descriptions by specifying which properties must be included, how they should be structured, and what values are permitted. Schemas are built upon one or more vocabularies and the schema constraints (e.g., data types, formatting, allowed values) that define the syntax of the metadata created based on the schema to allow validation.

Schemas are defined for each resource type (data, application, infrastructure) of the data space catalogue and available for creating resource descriptions. Within Simpl-Open, it will not be possible to create multiple schemas for a resource type. Nevertheless, it would be possible to add other resource types with their specific schema to obtain the same result.

Each schema has several schema properties:

- **Mandatory properties**

    - **Default properties** that are imposed by Simpl-Open and are essential for its correct functioning,

    - **Custom mandatory properties** defined by the _Governance Authority_ to ensure interoperability both within and across data spaces.

- **Custom recommended properties** defined by the _Governance Authority_, optional to include, and may be left empty if not applicable.

![image-2025-7-11_11-35-2](media/BP02C__image-2025-7-11_11-35-2.png)

##### Actors

The following actors are involved:

- _Governance Authority_

##### Assumptions

The following assumptions are made:

- _Providers_ can propose (e.g. via email) modifications to a schema and suggest adjustments based on their expertise or requirements. Interactions with other data spaces also can also trigger the need of schema updates. The _Governance Authority_ will review and approve the changes via a manual process and implement the schema modifications.

    - The creation of a new schema uses a structured definition and it can based on predefined schemas (data, application, infrastructure) provided by Simpl-Open.
    - If a new version of a schema is created, resource descriptions referencing the previous version of the schema continue to be available without altering or revoking. It is up to the _Providers_ to update the resource descriptions to the new version of the schema. The creation of a resource description is always based on the latest version of a schema.
    - The revocation of a schema does not alter or revoke resource descriptions referencing the revoked schema. New resource descriptions can only use schemas that are not revoked.

- External vocabularies can be referred from the schema to describe e.g., domain-specific properties of a resources type.
- The contract clauses schema is part of the default properties that are imposed by Simpl-Open:

    - Contract clause types: Service level agreement, license or billing schema.
    - One or more contract clause types can be used in the definition of a set of contract clauses.
    - The contract clauses of type license agreement and of type billing schema can only occur once in a set of contract clauses.

##### Prerequisites

The following prerequisites must be fulfilled:

- **Governance Authority setup:** the _Governance Authority_ must be setup before they can manage any schemas (Business Process 02A).
- **Internal vocabularies are configured:** the _Governance Authority_ has configured the catalogue with the corresponding vocabularies (Business Process 02B).
- **End-User authenticated & authorised:** the _End-User_ is authenticated and has the appropriate role and permissions to perform the steps in the process (Business Process 03B).

##### Details

The following shows the detailed business process diagram and gives the step descriptions.

![BP02C - Detailed View](media/BP02C__Detailed-View.bmp){width=632}

**Trigger resource description schema management**

The _Governance Authority_ decides whether to create a new schema, to create a new version of an existing schema, or to revoke an existing schema. This initiates resource description schema management.

**BP02C.01 Create a new schema**

The _Governance Authority_ creates the schema by providing a comprehensive and structured definition, detailing its custom mandatory and custom recommended properties, data types, constraints, validation rules, and any relationships or dependencies.

**BP02C.02 Create a new version of the schema**

The _Governance Authority_ selects an existing schema from the data space catalogue. The _Governance Authority_ creates the new version of the schema by providing a comprehensive and structured definition, detailing its custom mandatory and custom recommended properties, data types, constraints, validation rules, and any relationships or dependencies.

**BP02C.03 Revoke a schema**

The _Governance Authority_ revokes an existing schema if it becomes obsolete, superseded, or no longer relevant to the data space. Revocation ensures that the schema definition can no longer be used for creating or updating resource descriptions while maintaining historical records of data associated with it.

**BP02C.04 Validate the schema**

The full schema is then validated by performing the following checks:

- Syntactic validation of the schema according to the imposed structure, formatting and the presence of the default properties.

- Semantic validation of the schema properties based on the vocabularies used for defining the schema.

**BP02C.05 Publish the schema**

Upon successful validation, the new schema or new version of an existing schema is published in the data space catalogue. If it concerns the creation of a new version of an existing schema, the previous version is revoked.

**BP02C.06 Inform Providers about changes of the schema**

When a schema is created, a new version of a schema is created or a schema is revoked, _Providers_ are notified about changes (e.g. via email).

**BP02C.07 Send report**

Simpl-Open sends a report to the Governance Authority about validation issues of the schema .

**Outcomes**

- **Schema published or revoked:** The new schema, the new version of an existing schema, or the revocation of an existing schema is an outcome of resource description schema management. This makes the schema available for Providers for creating or updating resource descriptions, or unavailable in the case of revocation. (Business Process 5B).
- **Report related to invalid schema sent:** Validation report including details such as syntax errors, missing default properties, or invalid rules is sent to the _Governance Authority_,

---

<!-- field: relations -->
## Relations

**Children**

- 🔗 [SIMPL-11209 - Governance Authority – retrieving schemas and their versions](L1-SIMPL-11209/README.md) (L1 Requirement)
- 🔗 [SIMPL-11264 - Governance Authority - creating a new schema](L1-SIMPL-11264/README.md) (L1 Requirement)
- 🔗 [SIMPL-11265 - Governance Authority - creating a new version of an existing schema](L1-SIMPL-11265/README.md) (L1 Requirement)
- 🔗 [SIMPL-11267 - Governance Authority - revoking and retaining a schema](L1-SIMPL-11267/README.md) (L1 Requirement)
- 🔗 [SIMPL-11268 - Governance Authority – validating a schema](L1-SIMPL-11268/README.md) (L1 Requirement)
- 🔗 [SIMPL-11269 - Governance Authority – publishing a schema](L1-SIMPL-11269/README.md) (L1 Requirement)
- 🔗 [SIMPL-11271 - Governance Authority – notifying Providers about schema changes](L1-SIMPL-11271/README.md) (L1 Requirement)
- 🔗 [SIMPL-11275 - Governance Authority – receiving feedback about schema validation issues](L1-SIMPL-11275/README.md) (L1 Requirement)
- 🔗 [SIMPL-36389 - Simpl-Open provides DCAT-AP conformant schemas for resource descriptions](L1-SIMPL-36389/README.md) (L1 Requirement)

## What this folder holds

This page is the L0 item SIMPL-18787, which stands for the business process. Under it are 9 high-level requirements (L1), each with its detailed requirements (L2), the Epics that deliver them and the user stories that build them. In total **110 items:** 1 L0, 9 L1, 12 L2, 27 Epic, 61 User story.

| L1 | High-level requirement | Items under it |
| --- | --- | --- |
| [SIMPL-11209](L1-SIMPL-11209/README.md) | Governance Authority – retrieving schemas and their versions | 21 |
| [SIMPL-11264](L1-SIMPL-11264/README.md) | Governance Authority - creating a new schema | 17 |
| [SIMPL-11265](L1-SIMPL-11265/README.md) | Governance Authority - creating a new version of an existing schema | 13 |
| [SIMPL-11267](L1-SIMPL-11267/README.md) | Governance Authority - revoking and retaining a schema | 8 |
| [SIMPL-11268](L1-SIMPL-11268/README.md) | Governance Authority – validating a schema | 12 |
| [SIMPL-11269](L1-SIMPL-11269/README.md) | Governance Authority – publishing a schema | 8 |
| [SIMPL-11271](L1-SIMPL-11271/README.md) | Governance Authority – notifying Providers about schema changes | 6 |
| [SIMPL-11275](L1-SIMPL-11275/README.md) | Governance Authority – receiving feedback about schema validation issues | 8 |
| [SIMPL-36389](L1-SIMPL-36389/README.md) | Simpl-Open provides DCAT-AP conformant schemas for resource descriptions | 7 |

## Tree

Every item, with its level and title. Expand an item to see what is under it. User stories also show how far their development is: Planned, In development or Developed.

<details open>
<summary><a href="README.md">SIMPL-18787</a> <b>L0</b> · BP02C - Manage resource description schemas</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-11209/README.md">SIMPL-11209</a> <b>L1</b> · Governance Authority – retrieving schemas and their versions</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-11209/L2-SIMPL-11315/README.md">SIMPL-11315</a> <b>L2</b> · Governance Authority – retrieving schemas and schema versions</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-11209/L2-SIMPL-11315/Epic-SIMPL-12187/README.md">SIMPL-12187</a> <b>Epic</b> · Governance Authority - retrieving schemas and their versions via UI and API</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-11209/L2-SIMPL-11315/Epic-SIMPL-12187/Story-SIMPL-13343/README.md">SIMPL-13343</a> <b>User story</b> · Governance Authority - retrieving a list of all schemas metadata via API · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-11209/L2-SIMPL-11315/Epic-SIMPL-12187/Story-SIMPL-13345/README.md">SIMPL-13345</a> <b>User story</b> · Governance Authority - retrieving metadata for all versions of a schema via API · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-11209/L2-SIMPL-11315/Epic-SIMPL-12187/Story-SIMPL-13346/README.md">SIMPL-13346</a> <b>User story</b> · Governance Authority - retrieving metadata for all versions of a schema via UI · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-11209/L2-SIMPL-11315/Epic-SIMPL-12187/Story-SIMPL-13347/README.md">SIMPL-13347</a> <b>User story</b> · Governance Authority - retrieving the contents of the latest version of a schema via API · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-11209/L2-SIMPL-11315/Epic-SIMPL-12187/Story-SIMPL-15837/README.md">SIMPL-15837</a> <b>User story</b> · Governance Authority - retrieving a list of all schemas metadata and displaying them in UI · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-11209/L2-SIMPL-11315/Epic-SIMPL-12187/Story-SIMPL-20067/README.md">SIMPL-20067</a> <b>User story</b> · [UI] Governance Authority retrieving the contents of latest version of a schema via UI · <i>Developed</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-11209/L2-SIMPL-11315/Epic-SIMPL-12881/README.md">SIMPL-12881</a> <b>Epic</b> · Governance Authority - retrieving details of a schema via UI and API</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-11209/L2-SIMPL-11315/Epic-SIMPL-12881/Story-SIMPL-13364/README.md">SIMPL-13364</a> <b>User story</b> · Governance Authority - retrieving details of a schema version via API · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-11209/L2-SIMPL-11315/Epic-SIMPL-12881/Story-SIMPL-13365/README.md">SIMPL-13365</a> <b>User story</b> · Governance Authority - retrieving details of a schema version via a UI · <i>Developed</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-11209/L2-SIMPL-11315/Epic-SIMPL-30838/README.md">SIMPL-30838</a> <b>Epic</b> · Governance Authority - retrieving schemas and their versions via UI and API [Extension]</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-11209/L2-SIMPL-11315/Epic-SIMPL-30838/Story-SIMPL-32258/README.md">SIMPL-32258</a> <b>User story</b> · Governance Authority - retrieving list of schemas via API [Extension] · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-11209/L2-SIMPL-11315/Epic-SIMPL-30838/Story-SIMPL-32259/README.md">SIMPL-32259</a> <b>User story</b> · [UI] Governance Authority - retrieving list of schemas via UI [Extension] · <i>Planned</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-11209/L2-SIMPL-11315/Epic-SIMPL-30838/Story-SIMPL-32786/README.md">SIMPL-32786</a> <b>User story</b> · ENHANCE - Governance Authority - retrieving metadata for all versions of a schema via API · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-11209/L2-SIMPL-11315/Epic-SIMPL-30838/Story-SIMPL-32787/README.md">SIMPL-32787</a> <b>User story</b> · [ENHANCE][UI] - Governance Authority - retrieving metadata for all versions of a schema via UI · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-11209/L2-SIMPL-11315/Epic-SIMPL-30838/Story-SIMPL-32788/README.md">SIMPL-32788</a> <b>User story</b> · [ENHANCE] - Governance Authority - retrieving the contents of the latest version of a schema via API · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-11209/L2-SIMPL-11315/Epic-SIMPL-30838/Story-SIMPL-32790/README.md">SIMPL-32790</a> <b>User story</b> · [ENHANCE][UI] - Governance Authority - retrieving a list of all schemas metadata and displaying them in UI · <i>Developed</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-11209/L2-SIMPL-11315/Epic-SIMPL-30839/README.md">SIMPL-30839</a> <b>Epic</b> · Governance Authority - retrieving details of a schema via UI and API [Extension]</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-11209/L2-SIMPL-11315/Epic-SIMPL-30839/Story-SIMPL-32797/README.md">SIMPL-32797</a> <b>User story</b> · [ENHANCE][UI] - Governance Authority - retrieving details of a schema version via a UI · <i>Planned</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-11209/L2-SIMPL-11315/Epic-SIMPL-30839/Story-SIMPL-32798/README.md">SIMPL-32798</a> <b>User story</b> · [ENHANCE] - Governance Authority - retrieving details of a schema version via API · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-11264/README.md">SIMPL-11264</a> <b>L1</b> · Governance Authority - creating a new schema</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-11264/L2-SIMPL-11316/README.md">SIMPL-11316</a> <b>L2</b> · Governance Authority – creating a new schema for a new resource type</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-11264/L2-SIMPL-11316/Epic-SIMPL-12883/README.md">SIMPL-12883</a> <b>Epic</b> · Governance Authority – providing details of a new resource description schema via UI and API</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-11264/L2-SIMPL-11316/Epic-SIMPL-12883/Story-SIMPL-224/README.md">SIMPL-224</a> <b>User story</b> · Integrate the Schema Creation with the Frontend · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-11264/L2-SIMPL-11316/Epic-SIMPL-12883/Story-SIMPL-13353/README.md">SIMPL-13353</a> <b>User story</b> · Governance Authority – providing details of a new schema via an API · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-11264/L2-SIMPL-11316/Epic-SIMPL-12883/Story-SIMPL-13355/README.md">SIMPL-13355</a> <b>User story</b> · Governance Authority – providing details of a new schema via a UI · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-11264/L2-SIMPL-11316/Epic-SIMPL-12883/Story-SIMPL-20686/README.md">SIMPL-20686</a> <b>User story</b> · Automatic status assignment when creating schemas by resourceType · <i>Developed</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-11264/L2-SIMPL-11316/Epic-SIMPL-29148/README.md">SIMPL-29148</a> <b>Epic</b> · A Governance Authority provides a federated search schema</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-11264/L2-SIMPL-11316/Epic-SIMPL-29148/Story-SIMPL-31815/README.md">SIMPL-31815</a> <b>User story</b> · GA defines federated Search Schema via API · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-11264/L2-SIMPL-11316/Epic-SIMPL-29148/Story-SIMPL-31816/README.md">SIMPL-31816</a> <b>User story</b> · [UI] Trusted GA defines federated Search Schema via UI · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-11264/L2-SIMPL-11316/Epic-SIMPL-29148/Story-SIMPL-32800/README.md">SIMPL-32800</a> <b>User story</b> · [ENHANCE][UI] - Governance Authority – providing details of a new schema via a UI · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-11264/L2-SIMPL-11316/Epic-SIMPL-29148/Story-SIMPL-32801/README.md">SIMPL-32801</a> <b>User story</b> · [ENHANCE] - Automatic status assignment when creating schemas by resourceType · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-11264/L2-SIMPL-11316/Epic-SIMPL-29148/Story-SIMPL-32802/README.md">SIMPL-32802</a> <b>User story</b> · [ENHANCE] - Governance Authority – providing details of a new schema via an API · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-11264/L2-SIMPL-11316/Epic-SIMPL-29148/Story-SIMPL-33537/README.md">SIMPL-33537</a> <b>User story</b> · [API Implementation] - API to manage federated Search Schema · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-11264/L2-SIMPL-11316/Epic-SIMPL-29148/Story-SIMPL-33694/README.md">SIMPL-33694</a> <b>User story</b> · Governance Authority notifies Providers about schema changes only for RESOURCE schemas · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-11264/L2-SIMPL-20871/README.md">SIMPL-20871</a> <b>L2</b> · The Governance Authority  - versions a new schema</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-11264/L2-SIMPL-20871/Epic-SIMPL-20872/README.md">SIMPL-20872</a> <b>Epic</b> · Governance Authority – automatically assigning initial version number to a new schema using an algorithm</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-11264/L2-SIMPL-20871/Epic-SIMPL-20872/Story-SIMPL-20528/README.md">SIMPL-20528</a> <b>User story</b> · Governance Authority automatically assigning an initial version number to new schema based on the applicable versioning algorithm · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-11265/README.md">SIMPL-11265</a> <b>L1</b> · Governance Authority - creating a new version of an existing schema</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-11265/L2-SIMPL-11318/README.md">SIMPL-11318</a> <b>L2</b> · Governance Authority – creating a new version of an existing schema for a resource type</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-11265/L2-SIMPL-11318/Epic-SIMPL-12884/README.md">SIMPL-12884</a> <b>Epic</b> · Governance Authority – providing details of a new version of an existing resource description schema via UI and API</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-11265/L2-SIMPL-11318/Epic-SIMPL-12884/Story-SIMPL-13357/README.md">SIMPL-13357</a> <b>User story</b> · Governance Authority – providing details of a new version of an existing schema via API · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-11265/L2-SIMPL-11318/Epic-SIMPL-12884/Story-SIMPL-13358/README.md">SIMPL-13358</a> <b>User story</b> · Governance Authority – providing details of a new version of an existing schema via UI · <i>Developed</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-11265/L2-SIMPL-11318/Epic-SIMPL-29144/README.md">SIMPL-29144</a> <b>Epic</b> · A Governance Authority provides a new version of a federated search schema</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-11265/L2-SIMPL-11318/Epic-SIMPL-29144/Story-SIMPL-30850/README.md">SIMPL-30850</a> <b>User story</b> · [UI] Trusted GA create new version of federated search schema via UI · <i>In development</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-11265/L2-SIMPL-11318/Epic-SIMPL-29144/Story-SIMPL-31817/README.md">SIMPL-31817</a> <b>User story</b> · GA create new version of federated search schema via API · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-11265/L2-SIMPL-11318/Epic-SIMPL-29144/Story-SIMPL-32807/README.md">SIMPL-32807</a> <b>User story</b> · [ENHANCE] - Governance Authority – providing details of a new version of an existing schema via API · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-11265/L2-SIMPL-11318/Epic-SIMPL-29144/Story-SIMPL-32808/README.md">SIMPL-32808</a> <b>User story</b> · [ENHANCE][UI] - Governance Authority – providing details of a new version of an existing schema via UI · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-11265/L2-SIMPL-20873/README.md">SIMPL-20873</a> <b>L2</b> · The Governance Authority - versions a new version of a schema</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-11265/L2-SIMPL-20873/Epic-SIMPL-20874/README.md">SIMPL-20874</a> <b>Epic</b> · Governance Authority – automatically assigning a version number to new version of a schema using an algorithm</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-11265/L2-SIMPL-20873/Epic-SIMPL-20874/Story-SIMPL-20534/README.md">SIMPL-20534</a> <b>User story</b> · Governance Authority automatically assigning the next version number, based on the applicable versioning algorithm · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-11265/L2-SIMPL-20873/Epic-SIMPL-20874/Story-SIMPL-20770/README.md">SIMPL-20770</a> <b>User story</b> · [UI] Remove version number field from Create Schema Version screen · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-11267/README.md">SIMPL-11267</a> <b>L1</b> · Governance Authority - revoking and retaining a schema</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-11267/L2-SIMPL-11320/README.md">SIMPL-11320</a> <b>L2</b> · Governance Authority – revoking a schema</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-11267/L2-SIMPL-11320/Epic-SIMPL-12886/README.md">SIMPL-12886</a> <b>Epic</b> · Governance Authority – revoking a schema via UI and API</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-11267/L2-SIMPL-11320/Epic-SIMPL-12886/Story-SIMPL-13360/README.md">SIMPL-13360</a> <b>User story</b> · Governance Authority – revoking a schema via API · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-11267/L2-SIMPL-11320/Epic-SIMPL-12886/Story-SIMPL-13361/README.md">SIMPL-13361</a> <b>User story</b> · [UI] Governance Authority revoking a schema via UI · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-11267/L2-SIMPL-11321/README.md">SIMPL-11321</a> <b>L2</b> · Governance Authority – retaining a revoked schema for existing resource descriptions</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-11267/L2-SIMPL-11321/Epic-SIMPL-12890/README.md">SIMPL-12890</a> <b>Epic</b> · Governance Authority – retaining revoked schema for referencing</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-11267/L2-SIMPL-11321/Epic-SIMPL-12890/Story-SIMPL-14354/README.md">SIMPL-14354</a> <b>User story</b> · Governance Authority – retaining revoked schema for referencing where the schema was revoked via API · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-11267/L2-SIMPL-11321/Epic-SIMPL-12890/Story-SIMPL-14701/README.md">SIMPL-14701</a> <b>User story</b> · Governance Authority – retaining revoked schema for referencing where the schema was revoked via UI · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-11268/README.md">SIMPL-11268</a> <b>L1</b> · Governance Authority – validating a schema</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-11268/L2-SIMPL-11323/README.md">SIMPL-11323</a> <b>L2</b> · Governance Authority – validating a schema’s syntax, semantics, and default properties</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-11268/L2-SIMPL-11323/Epic-SIMPL-13598/README.md">SIMPL-13598</a> <b>Epic</b> · Governance Authority – validating a schema’s syntax and ensuring default properties</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-11268/L2-SIMPL-11323/Epic-SIMPL-13598/Story-SIMPL-14703/README.md">SIMPL-14703</a> <b>User story</b> · Governance Authority – validating a schema’s syntax and ensuring default properties · <i>Developed</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-11268/L2-SIMPL-11323/Epic-SIMPL-23800/README.md">SIMPL-23800</a> <b>Epic</b> · Governance Authority – validating a schema’s semantics</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-11268/L2-SIMPL-11323/Epic-SIMPL-23800/Story-SIMPL-22407/README.md">SIMPL-22407</a> <b>User story</b> · [API] Governance Authority – validating a schema’s semantics · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-11268/L2-SIMPL-11323/Epic-SIMPL-23800/Story-SIMPL-24174/README.md">SIMPL-24174</a> <b>User story</b> · [UI] Governance Authority – semantic validation message after submitting a schema · <i>Developed</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-11268/L2-SIMPL-11323/Epic-SIMPL-26104/README.md">SIMPL-26104</a> <b>Epic</b> · Governance Authority – validating a schema’s syntax and ensuring default properties - Improvement</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-11268/L2-SIMPL-11323/Epic-SIMPL-26104/Story-SIMPL-26105/README.md">SIMPL-26105</a> <b>User story</b> · Governance Authority – validating a schema’s syntax and ensuring UUID and Version default properties - improvement · <i>Developed</i></div>
</blockquote>
</details>
<div>&emsp;&thinsp;<a href="L1-SIMPL-11268/L2-SIMPL-11323/Epic-SIMPL-26926/README.md">SIMPL-26926</a> <b>Epic</b> · Governance Authority – validating a schema’s syntax and ensuring default properties [Improvement]</div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-11268/L2-SIMPL-11323/Epic-SIMPL-29120/README.md">SIMPL-29120</a> <b>Epic</b> · Governance Authority – validating a schema’s syntax and ensuring default properties [Extension]</div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-11268/L2-SIMPL-11323/Epic-SIMPL-29972/README.md">SIMPL-29972</a> <b>Epic</b> · Governance Authority – validating a schema’s syntax and ensuring default properties [Extension Consent]</div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-11268/L2-SIMPL-11323/Epic-SIMPL-30840/README.md">SIMPL-30840</a> <b>Epic</b> · Governance Authority – validating a schema’s syntax and ensuring default properties [Extension]</div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-11269/README.md">SIMPL-11269</a> <b>L1</b> · Governance Authority – publishing a schema</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-11269/L2-SIMPL-11328/README.md">SIMPL-11328</a> <b>L2</b> · Governance Authority - publishing a validated schema</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-11269/L2-SIMPL-11328/Epic-SIMPL-12891/README.md">SIMPL-12891</a> <b>Epic</b> · Governance Authority - publishing a validated schema</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-11269/L2-SIMPL-11328/Epic-SIMPL-12891/Story-SIMPL-19992/README.md">SIMPL-19992</a> <b>User story</b> · API for Subscription Management of Publishing Events · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-11269/L2-SIMPL-11328/Epic-SIMPL-12891/Story-SIMPL-20529/README.md">SIMPL-20529</a> <b>User story</b> · [API] Governance Authority -  change the status of a schema via API · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-11269/L2-SIMPL-11328/Epic-SIMPL-12891/Story-SIMPL-20530/README.md">SIMPL-20530</a> <b>User story</b> · [UI] Governance Authority changes the status of a schema via UI · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-11269/L2-SIMPL-11328/Epic-SIMPL-12891/Story-SIMPL-21835/README.md">SIMPL-21835</a> <b>User story</b> · API for Schema Managament Service Notification and Trigger Schema Update (Catalog) · <i>Developed</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-11269/L2-SIMPL-11328/Epic-SIMPL-29227/README.md">SIMPL-29227</a> <b>Epic</b> · Governance Authority - publishing a validated federated search schema</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-11269/L2-SIMPL-11328/Epic-SIMPL-29227/Story-SIMPL-31098/README.md">SIMPL-31098</a> <b>User story</b> · Governance Authority - publishing a validated federated search schema · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-11271/README.md">SIMPL-11271</a> <b>L1</b> · Governance Authority – notifying Providers about schema changes</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-11271/L2-SIMPL-11333/README.md">SIMPL-11333</a> <b>L2</b> · Governance Authority – notifying Providers about schema changes</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-11271/L2-SIMPL-11333/Epic-SIMPL-13601/README.md">SIMPL-13601</a> <b>Epic</b> · Governance Authority – notifying Providers about resource description schema changes</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-11271/L2-SIMPL-11333/Epic-SIMPL-13601/Story-SIMPL-14709/README.md">SIMPL-14709</a> <b>User story</b> · Governance Authority – notifying Providers about when publishing a new schema · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-11271/L2-SIMPL-11333/Epic-SIMPL-13601/Story-SIMPL-14712/README.md">SIMPL-14712</a> <b>User story</b> · Governance Authority – notifying Providers about schema changes - new version of the schema · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-11271/L2-SIMPL-11333/Epic-SIMPL-13601/Story-SIMPL-14791/README.md">SIMPL-14791</a> <b>User story</b> · Governance Authority – notifying Providers about schema changes - revoked schema · <i>Developed</i></div>
</blockquote>
</details>
<div>&emsp;&thinsp;<a href="L1-SIMPL-11271/L2-SIMPL-11333/Epic-SIMPL-27331/README.md">SIMPL-27331</a> <b>Epic</b> · Governance Authority – notifying Providers about schema changes [Improvement]</div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-11275/README.md">SIMPL-11275</a> <b>L1</b> · Governance Authority – receiving feedback about schema validation issues</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-11275/L2-SIMPL-11334/README.md">SIMPL-11334</a> <b>L2</b> · Governance Authority – receiving feedback and report about schema validation issues</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-11275/L2-SIMPL-11334/Epic-SIMPL-13599/README.md">SIMPL-13599</a> <b>Epic</b> · Governance Authority – receiving a schema validation report</div>
<details>
<summary><a href="L1-SIMPL-11275/L2-SIMPL-11334/Epic-SIMPL-13604/README.md">SIMPL-13604</a> <b>Epic</b> · Governance Authority – receiving feedback about submitting an invalid schema</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-11275/L2-SIMPL-11334/Epic-SIMPL-13604/Story-SIMPL-14795/README.md">SIMPL-14795</a> <b>User story</b> · [API] Governance Authority – receiving an error message when submitting a syntactically invalid schema · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-11275/L2-SIMPL-11334/Epic-SIMPL-13604/Story-SIMPL-14796/README.md">SIMPL-14796</a> <b>User story</b> · [API] Governance Authority – receiving an error message about submitting an invalid schema - missing mandatory or default property · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-11275/L2-SIMPL-11334/Epic-SIMPL-13604/Story-SIMPL-14797/README.md">SIMPL-14797</a> <b>User story</b> · [API] Governance Authority – receiving an error message about submitting a schema not complying with its validation rules · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-11275/L2-SIMPL-11334/Epic-SIMPL-13604/Story-SIMPL-24172/README.md">SIMPL-24172</a> <b>User story</b> · [UI] Governance Authority – displaying an error message when submitting a syntactically invalid schema · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-11275/L2-SIMPL-11334/Epic-SIMPL-13604/Story-SIMPL-24173/README.md">SIMPL-24173</a> <b>User story</b> · [UI] Governance Authority – receiving a notification about submitting an invalid schema - missing mandatory or default property · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-36389/README.md">SIMPL-36389</a> <b>L1</b> · Simpl-Open provides DCAT-AP conformant schemas for resource descriptions</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-36389/L2-SIMPL-36390/README.md">SIMPL-36390</a> <b>L2</b> · Simpl-Open provides DCAT-AP conformant baseline schemas</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-36389/L2-SIMPL-36390/Epic-SIMPL-36368/README.md">SIMPL-36368</a> <b>Epic</b> · DCAT-AP conformant baseline schemas for data, application and infrastructure resources</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-36389/L2-SIMPL-36390/Epic-SIMPL-36368/Story-SIMPL-36420/README.md">SIMPL-36420</a> <b>User story</b> · Governance Authority makes DCAT-AP baseline schemas available · <i>In development</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-36389/L2-SIMPL-36390/Epic-SIMPL-36368/Story-SIMPL-36424/README.md">SIMPL-36424</a> <b>User story</b> · Provider publishes a resource description using a DCAT-AP schema · <i>Planned</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-36389/L2-SIMPL-36390/Epic-SIMPL-36368/Story-SIMPL-36427/README.md">SIMPL-36427</a> <b>User story</b> · Consumer finds and consumes DCAT-AP resource descriptions · <i>Planned</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-36389/L2-SIMPL-36390/Epic-SIMPL-36369/README.md">SIMPL-36369</a> <b>Epic</b> · Automatic addition of missing default schemas at startup</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-36389/L2-SIMPL-36390/Epic-SIMPL-36369/Story-SIMPL-36434/README.md">SIMPL-36434</a> <b>User story</b> · Default resource description schemas are available after deployment · <i>Planned</i></div>
</blockquote>
</details>
</blockquote>
</details>
</blockquote>
</details>
</blockquote>
</details>

---

_Generated by `tools/build-requirements/build.py` from the foundations repositories `requirements` and `business-processes`. Manual changes here will be overwritten._
