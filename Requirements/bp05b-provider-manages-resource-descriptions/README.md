> **Simpl-Open requirements.** [Requirements index](../README.md) · [PBI Browser](../pbi-browser.md#pbi-browser) · [Traceability Tree](../pbi-browser.md#traceability-tree)

<!--
key: SIMPL-10768
type: L0 Requirement
summary: "BP05B – Provider manages resource descriptions"
status: In Progress
priority: Low
impact_on: Business
published: "Yes"
requirement_type: [Functional]
requirement_version: "1.0"
children: [SIMPL-12897, SIMPL-14640, SIMPL-14687, SIMPL-14688, SIMPL-14699, SIMPL-14728, SIMPL-14729, SIMPL-21117, SIMPL-21118]
created: 2025-02-26
updated: 2026-12-06
-->

# BP05B – Provider manages resource descriptions

> **Trace:** [Requirements](../README.md) › BP05B · SIMPL-10768 (L0)
>
> **L0 Requirement** · PUBLISHED IN WEB SITE: **Yes** · Requirement Type: **Functional** · Impact on: **Business**
>
> **See also:** [Business process description](business-process.md) · [Dynamic view](bp05b-dynamic-view.md)

<!-- field: description -->
## Description

Link BP05B: BP05B – Provider manages resource descriptions - SIMPL - Confluence

---

<!-- field: linked_page -->
## BP05B – Provider manages resource descriptions

##### Summary of changes

| | | | |
| --- | --- | --- | --- |
| C1 | Moving notifications of consumers from the Governance Authority to the provider | Details&gt;Diagram&gt;Diagram modified | APPROVED |
| C1 | Prerequisites added: • SA01 – Data orchestration used by a Participant • SA04 - Provider manages deployment scripts | Prerequisites&gt;Description updated Details&gt;Diagram&gt;Diagram updated | APPROVED |

##### Overview

![image-2025-6-11_15-42-53](media/BP05B__image-2025-6-11_15-42-53.png)

This business process covers the management of resource descriptions in the data space catalogue by both a _Provider_ and the _Governance Authority_.

It includes the following main steps:

- **Create a new resource description:** The _Provider_ creates a new resource description with the required and optional contents, signs and submits it to the _Governance Authority_ for publication in the data space catalogue.
- **Create a new version of a resource description:** The _Provider_ creates a new version of a resource description based on an already existing resource description, updates the contents, signs and submits it to the _Governance Authority_ for publication in the data space catalogue. This corresponds to an update, as resource descriptions are immutable and cannot be changed.
- **Request resource description revocation:** The _Provider_ sends a request to revoke a resource description from the data space catalogue to the _Governance Authority_
- **Publish a resource description:** Having received a request to create a new resource description, or a new version of a resource description, the _Governance Authority_ validates the received resource description and publishes it in the data space catalogue, if valid. Consumers of an existing resource description are informed about the new version. The old version of the resource description is revoked by the _Governance Authority._
- **Revoke a resource description:** Having received a request to revoke a resource description, the _Governance Authority_ revokes the resource description from the data space catalogue. Consumers of the resource description are informed about the revocation.

##### Actors

The following actors are involved:

- _Governance Authority_
- _Provider_

##### Assumptions

The following assumptions are made:

- The creation of a new resource description or a new version of a resource description always uses the latest version of a schema.
- If a new version of a resource description is created, usage contracts based on the old version continue without alteration.
- The revocation of a resource description does not alter or terminate usage contracts based on the specific resource description, which can still be inspected by the _Consumer_. Only new usage contracts are not possible any more with the revoked resource description, as they are no longer available in the data space catalogue.

##### Prerequisites

The following prerequisites must be fulfilled:

- **Data space is configured:** The _Governance Authority_ has configured the data space catalogue with the corresponding vocabulary and schemas (containing quality rules) to have the general structure of a resource description (Business Process 2).
- **Provider onboarded:** The _Provider_ must be successfully onboarded (Business Processes 3A).
- **Data/Application workflows are available:** The (_Data_ or _Application) Provider_ successfully has created/updated orchestration workflows which can be referred to by a resource description (Support Activity 1 and 8).
- **Deployment scripts are available:** The (_Infrastructure) Provider_ successfully has created/updated deployment scripts which can be referred to by a resource description (Support Activity 4).
- **Policy templates are defined:** The _Provider_ has defined policy templates which can be used to define policies (Support Activity 5).
- **Metadata quality rules are available:** The _Governance Authority_ has configured the medatada quality rules which are evaluted during resource description creation (Support Activity 6).

##### Details

The following shows the detailed business process diagram and gives the step descriptions.

![image-2026-3-23_14-29-38](media/BP05B__image-2026-3-23_14-29-38.png)

**Trigger resource description management**

The _Provider_ decides whether to create a new resource description, to create a new version of an existing own resource description, or to revoke an existing own resource description. This initiates resource description management.

**BP05B.01 Create a new resource description**

The _Provider_ selects the resource type, data, application or infrastructure, and enters required and optional common metadata in the new resource description.

**BP05B.02 Add resource type specific metadata**

Depending on the selected resource type, the _Provider_ adds the resource type specific required and optional metadata.

**BP05B.03 Add policy and contract related metadata**

For access and usage control, the _Provider_ configures the policies that shall be applied to the new resource. Furthermore, the _Provider_ needs to add required and optional metadata related to the usage contract for the specific resource.

**BP05B.04 Sign and submit the resource description**

After creating a new resource definition, or creating a new version of a resource description, the _Provider_ signs new resource description with the _Provider's_ credentials and submits it to the _Governance Authority_.

**BP05B.05 Validate the resource description**

When receiving a request to publish a new resource description, or a new version of a resource description, the _Governance Authority_ performs the following validations:

- Syntactic validation.
- Semantic validation against schema and vocabulary.
- Validation of quality rules.

**BP05B.06 Remediate validation issues**

In case of validation issues, the _Governance Authority_ informs the _Provider_ about the issues. The _Provider_ must remediate the issues and submit the resource description again to the _Governance Authority_ for publication.

**BP05B.07 Publish the resource description**

Upon successful validation, the new (or new version of the) resource description is published in the data space catalogue.

**BP05B.08 Create a new version of a resource description**

The _Provider_ selects a previously published resource description and initiates the creation of a new version of this resource description. The _Provider_ updates the required and optional metadata in this new version.

**BP05B.09 Update resource type specific metadata**

Similar to step BP05B06 the resource type specific metadata can be updated for a new version of a resource description.

**BP05B.10 Update policies and contract related metadata**

Similar to step BP05B.07 the policies and contract related metadata can be updated for a new version of a resource description.

After this step, the creation of a new version of a resource description continues with signing and submitting, in the same way as for a new resource description.

**BP05B.11 Revoke the previous version of the resource description**

If the new version of the resource description is valid, the _Governance Authority_ revokes the current resource description version.

**BP05B.12 Inform about new version**

If a resource description is updated, the _Consumers_ of this resource are informed about the new version in the data space catalogue.

**BP05B.13 Request resource description revocation**

The _Provider_ selects a previously published resource description and initiates the revocation of this resource description.

**BP05B.14 Revoke a resource description**

Upon receiving a request for revocation, the _Governance Authority_ revokes the resource description from the data space catalogue.

**BP05B.15 Inform about revocation**

If a resource description is revoked, the _Consumers_ of this resource are informed about the revocation.

**Outcomes**

- **Resource description published:** The publication of a new resource description, or a new version of a resource description is an outcome of resource description management. This makes the resource description discoverable for other _Participants_ (Business Process 6).
- **Resource description revoked:** The revocation of an existing resource description is an outcome of resource description management.

---

<!-- field: relations -->
## Relations

**Children**

- 🔗 [SIMPL-12897 - A Provider consults its own Resource descriptions](L1-SIMPL-12897/README.md) (L1 Requirement)
- 🔗 [SIMPL-14640 - The Governance Authority revokes a resource description](L1-SIMPL-14640/README.md) (L1 Requirement)
- 🔗 [SIMPL-14687 - The Governance Authority publishes a Resource description](L1-SIMPL-14687/README.md) (L1 Requirement)
- 🔗 [SIMPL-14688 - A Provider creates a new Resource description](L1-SIMPL-14688/README.md) (L1 Requirement)
- 🔗 [SIMPL-14699 - A Provider requests the revocation of a Resource description](L1-SIMPL-14699/README.md) (L1 Requirement)
- 🔗 [SIMPL-14728 - A Provider creates a new version of a Resource description](L1-SIMPL-14728/README.md) (L1 Requirement)
- 🔗 [SIMPL-14729 - A Provider signs and submits a new Resource description or a new version of a Resource description](L1-SIMPL-14729/README.md) (L1 Requirement)
- 🔗 [SIMPL-21117 - The Provider notifies Consumers about the revocation of a resource description](L1-SIMPL-21117/README.md) (L1 Requirement)
- 🔗 [SIMPL-21118 - A Provider notifies Consumers about a new version of a Resource description](L1-SIMPL-21118/README.md) (L1 Requirement)

## What this folder holds

This page is the L0 item SIMPL-10768, which stands for the business process. Under it are 9 high-level requirements (L1), each with its detailed requirements (L2), the Epics that deliver them and the user stories that build them. In total **234 items:** 1 L0, 9 L1, 32 L2, 63 Epic, 129 User story.

| L1 | High-level requirement | Items under it |
| --- | --- | --- |
| [SIMPL-12897](L1-SIMPL-12897/README.md) | A Provider consults its own Resource descriptions | 19 |
| [SIMPL-14640](L1-SIMPL-14640/README.md) | The Governance Authority revokes a resource description | 4 |
| [SIMPL-14687](L1-SIMPL-14687/README.md) | The Governance Authority publishes a Resource description | 46 |
| [SIMPL-14688](L1-SIMPL-14688/README.md) | A Provider creates a new Resource description | 91 |
| [SIMPL-14699](L1-SIMPL-14699/README.md) | A Provider requests the revocation of a Resource description | 4 |
| [SIMPL-14728](L1-SIMPL-14728/README.md) | A Provider creates a new version of a Resource description | 37 |
| [SIMPL-14729](L1-SIMPL-14729/README.md) | A Provider signs and submits a new Resource description or a new version of a Resource description | 16 |
| [SIMPL-21117](L1-SIMPL-21117/README.md) | The Provider notifies Consumers about the revocation of a resource description | 4 |
| [SIMPL-21118](L1-SIMPL-21118/README.md) | A Provider notifies Consumers about a new version of a Resource description | 3 |

## Tree

Every item, with its level and title. Expand an item to see what is under it. User stories also show how far their development is: Planned, In development or Developed.

<details open>
<summary><a href="README.md">SIMPL-10768</a> <b>L0</b> · BP05B – Provider manages resource descriptions</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-12897/README.md">SIMPL-12897</a> <b>L1</b> · A Provider consults its own Resource descriptions</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-12897/L2-SIMPL-12898/README.md">SIMPL-12898</a> <b>L2</b> · A Provider consults an overview of its Resource descriptions</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-12897/L2-SIMPL-12898/Epic-SIMPL-12899/README.md">SIMPL-12899</a> <b>Epic</b> · A Provider consults an overview of its Resource descriptions via UI and API</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-12897/L2-SIMPL-12898/Epic-SIMPL-12899/Story-SIMPL-2295/README.md">SIMPL-2295</a> <b>User story</b> · Displaying a list of a provider's own self-descriptions · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-12897/L2-SIMPL-12898/Epic-SIMPL-12899/Story-SIMPL-11277/README.md">SIMPL-11277</a> <b>User story</b> · API to provide a list of a provider's own resource descriptions · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-12897/L2-SIMPL-12898/Epic-SIMPL-12899/Story-SIMPL-15584/README.md">SIMPL-15584</a> <b>User story</b> · [API] API to provide a list of a provider's own resource descriptions (SD tooling) · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-12897/L2-SIMPL-12898/Epic-SIMPL-12899/Story-SIMPL-18524/README.md">SIMPL-18524</a> <b>User story</b> · Using identity attributes in the API to provide a list of a provider's own resource descriptions · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-12897/L2-SIMPL-12903/README.md">SIMPL-12903</a> <b>L2</b> · A Provider consults the details of one of its own resource descriptions</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-12897/L2-SIMPL-12903/Epic-SIMPL-12905/README.md">SIMPL-12905</a> <b>Epic</b> · A Provider consults the full contents of one of its own Resource descriptions via UI and API</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-12897/L2-SIMPL-12903/Epic-SIMPL-12905/Story-SIMPL-9838/README.md">SIMPL-9838</a> <b>User story</b> · Display self-description details · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-12897/L2-SIMPL-12903/Epic-SIMPL-12905/Story-SIMPL-11293/README.md">SIMPL-11293</a> <b>User story</b> · API to provide the full content of a publisher's resource description · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-12897/L2-SIMPL-12903/Epic-SIMPL-12905/Story-SIMPL-15622/README.md">SIMPL-15622</a> <b>User story</b> · [API] API to provide the full contents of a provider's own resource description to the UI · <i>Developed</i></div>
</blockquote>
</details>
<div>&emsp;&thinsp;<a href="L1-SIMPL-12897/L2-SIMPL-12903/Epic-SIMPL-25590/README.md">SIMPL-25590</a> <b>Epic</b> · A Provider consults the policies of one of its own resource descriptions via UI</div>
<details>
<summary><a href="L1-SIMPL-12897/L2-SIMPL-12903/Epic-SIMPL-30292/README.md">SIMPL-30292</a> <b>Epic</b> · A Provider triggers the update of the resource consent assertion related to a selected resource description via UI</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-12897/L2-SIMPL-12903/Epic-SIMPL-30292/Story-SIMPL-36072/README.md">SIMPL-36072</a> <b>User story</b> · A Provider selects a resource description and triggers the update of the resource consent status · <i>Planned</i></div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-12897/L2-SIMPL-12904/README.md">SIMPL-12904</a> <b>L2</b> · A Provider consults the version history of one of its own resource descriptions</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-12897/L2-SIMPL-12904/Epic-SIMPL-13658/README.md">SIMPL-13658</a> <b>Epic</b> · A Provider consults the version history of one of its own resource descriptions</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-12897/L2-SIMPL-12904/Epic-SIMPL-13658/Story-SIMPL-21646/README.md">SIMPL-21646</a> <b>User story</b> · [UI] A provider consults the version history of a resource description · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-12897/L2-SIMPL-12904/Epic-SIMPL-13658/Story-SIMPL-21647/README.md">SIMPL-21647</a> <b>User story</b> · [API] A provider consults the version history of a resource description via API (SD tooling) · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-12897/L2-SIMPL-12904/Epic-SIMPL-13658/Story-SIMPL-21648/README.md">SIMPL-21648</a> <b>User story</b> · [API] The Governance authority provides the version history of a resource description via API (Query mapper) · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-14640/README.md">SIMPL-14640</a> <b>L1</b> · The Governance Authority revokes a resource description</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-14640/L2-SIMPL-14641/README.md">SIMPL-14641</a> <b>L2</b> · The Governance Authority revokes a resource description</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-14640/L2-SIMPL-14641/Epic-SIMPL-18025/README.md">SIMPL-18025</a> <b>Epic</b> · The Governance Authority revokes a resource description</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14640/L2-SIMPL-14641/Epic-SIMPL-18025/Story-SIMPL-19789/README.md">SIMPL-19789</a> <b>User story</b> · [API] The Governance Authority revokes a Resource Description (Query Mapper) · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14640/L2-SIMPL-14641/Epic-SIMPL-18025/Story-SIMPL-22059/README.md">SIMPL-22059</a> <b>User story</b> · [API] The Governance Authority revokes a Resource Description (Catalogue) · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-14687/README.md">SIMPL-14687</a> <b>L1</b> · The Governance Authority publishes a Resource description</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-14687/L2-SIMPL-14689/README.md">SIMPL-14689</a> <b>L2</b> · The Governance Authority validates the schema of a new Resource description or a new version of a Resource Description</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-14687/L2-SIMPL-14689/Epic-SIMPL-17332/README.md">SIMPL-17332</a> <b>Epic</b> · The Governance Authority checks the schema of a new resource description or a new version of a resource description</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14687/L2-SIMPL-14689/Epic-SIMPL-17332/Story-SIMPL-21592/README.md">SIMPL-21592</a> <b>User story</b> · [API] The Governance Authority checks the schema of a new resource description or a new version of a resource description · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-14687/L2-SIMPL-14746/README.md">SIMPL-14746</a> <b>L2</b> · The Governance Authority notifies a Provider about an inactive schema</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-14687/L2-SIMPL-14746/Epic-SIMPL-17798/README.md">SIMPL-17798</a> <b>Epic</b> · The Governance Authority notifies a Provider about an invalid schema</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14687/L2-SIMPL-14746/Epic-SIMPL-17798/Story-SIMPL-21597/README.md">SIMPL-21597</a> <b>User story</b> · [API] The Governance Authority notifies a Provider about an invalid schema · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-14687/L2-SIMPL-14747/README.md">SIMPL-14747</a> <b>L2</b> · The Governance Authority validates the syntax of a new Resource description or a new version of a Resource Description</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-14687/L2-SIMPL-14747/Epic-SIMPL-982/README.md">SIMPL-982</a> <b>Epic</b> · The Governance Authority checks the syntax of a new Resource description or a new version of a Resource Description</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14687/L2-SIMPL-14747/Epic-SIMPL-982/Story-SIMPL-488/README.md">SIMPL-488</a> <b>User story</b> · Syntax Validation Engine · <i>Developed</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-14687/L2-SIMPL-14747/Epic-SIMPL-18402/README.md">SIMPL-18402</a> <b>Epic</b> · The Governance Authority validates the syntax of the policies assigned to a new Resource description or a new version of a Resource Description</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14687/L2-SIMPL-14747/Epic-SIMPL-18402/Story-SIMPL-31674/README.md">SIMPL-31674</a> <b>User story</b> · [UI] Provider sees the policy syntax validation outcome in the RD editor for new RD version · <i>In development</i></div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-14687/L2-SIMPL-14748/README.md">SIMPL-14748</a> <b>L2</b> · The Governance Authority provides feedback to a Provider about syntax validation errors</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-14687/L2-SIMPL-14748/Epic-SIMPL-17801/README.md">SIMPL-17801</a> <b>Epic</b> · The Governance Authority notifies a Provider about syntax validation errors</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14687/L2-SIMPL-14748/Epic-SIMPL-17801/Story-SIMPL-21591/README.md">SIMPL-21591</a> <b>User story</b> · [API] The Governance Authority notifies a Provider about syntax validation errors · <i>Developed</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-14687/L2-SIMPL-14748/Epic-SIMPL-25371/README.md">SIMPL-25371</a> <b>Epic</b> · The Governance Authority provides feedback to a Provider about syntax validation errors of a policy</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14687/L2-SIMPL-14748/Epic-SIMPL-25371/Story-SIMPL-31640/README.md">SIMPL-31640</a> <b>User story</b> · [API] The Governance Authority provides feedback to a Provider about policy syntax validation errors · <i>In development</i></div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-14687/L2-SIMPL-14749/README.md">SIMPL-14749</a> <b>L2</b> · The Governance Authority validates the semantics of a new Resource description or a new version of a Resource Description</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-14687/L2-SIMPL-14749/Epic-SIMPL-889/README.md">SIMPL-889</a> <b>Epic</b> · The Governance Authority checks the semantics of a new Resource description or a new version of a Resource Description</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14687/L2-SIMPL-14749/Epic-SIMPL-889/Story-SIMPL-490/README.md">SIMPL-490</a> <b>User story</b> · Semantic Validation Engine · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14687/L2-SIMPL-14749/Epic-SIMPL-889/Story-SIMPL-491/README.md">SIMPL-491</a> <b>User story</b> · Semantic Validation of Self-Description · <i>Developed</i></div>
</blockquote>
</details>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14687/L2-SIMPL-14749/Epic-SIMPL-29978/README.md">SIMPL-29978</a> <b>Epic</b> · The Governance Authority checks the semantics of a new Resource description or a new version of a Resource Description [Extension Consent]</div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-14687/L2-SIMPL-14750/README.md">SIMPL-14750</a> <b>L2</b> · The Governance Authority provides feedback to a Provider about semantic validation errors</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-14687/L2-SIMPL-14750/Epic-SIMPL-18040/README.md">SIMPL-18040</a> <b>Epic</b> · The Governance Authority provides feedback to a Provider about semantic validation errors</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14687/L2-SIMPL-14750/Epic-SIMPL-18040/Story-SIMPL-21593/README.md">SIMPL-21593</a> <b>User story</b> · [API] The Governance Authority notifies a Provider about semantic validation errors · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-14687/L2-SIMPL-14753/README.md">SIMPL-14753</a> <b>L2</b> · The Governance Authority publishes a new Resource description or a new version of a Resource description </summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14687/L2-SIMPL-14753/Epic-SIMPL-4890/README.md">SIMPL-4890</a> <b>Epic</b> · The Governance Authority publishes a new resource description or a new version of a resource description</div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-14687/L2-SIMPL-14754/README.md">SIMPL-14754</a> <b>L2</b> · The Governance Authority revokes the previous version of a Resource description</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-14687/L2-SIMPL-14754/Epic-SIMPL-18041/README.md">SIMPL-18041</a> <b>Epic</b> · The Governance Authority revokes the previous version of a new version of a resource description</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14687/L2-SIMPL-14754/Epic-SIMPL-18041/Story-SIMPL-21644/README.md">SIMPL-21644</a> <b>User story</b> · [API] The Governance Authority revokes the previous version of a new version of a resource description · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-14687/L2-SIMPL-14864/README.md">SIMPL-14864</a> <b>L2</b> · The Governance Authority validates the versioning of a new version of a Resource description</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-14687/L2-SIMPL-14864/Epic-SIMPL-17799/README.md">SIMPL-17799</a> <b>Epic</b> · The Governance Authority checks the version number of a new version of a Resource description</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14687/L2-SIMPL-14864/Epic-SIMPL-17799/Story-SIMPL-21596/README.md">SIMPL-21596</a> <b>User story</b> · [API] The Governance Authority checks the version number of a new version of a Resource description · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-14687/L2-SIMPL-14865/README.md">SIMPL-14865</a> <b>L2</b> · The Governance Authority notifies a Provider about wrong versioning of new versions of a Resource description</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-14687/L2-SIMPL-14865/Epic-SIMPL-17800/README.md">SIMPL-17800</a> <b>Epic</b> · The Governance Authority notifies a Provider about a wrong version number of a new version of a Resource description</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14687/L2-SIMPL-14865/Epic-SIMPL-17800/Story-SIMPL-21594/README.md">SIMPL-21594</a> <b>User story</b> · [API] The Governance Authority notifies a Provider about a wrong version number of a new version of a Resource description · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-14687/L2-SIMPL-22687/README.md">SIMPL-22687</a> <b>L2</b> · The Governance Authority evaluates the metadata quality of a new resource description or a new version of a resource description</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-14687/L2-SIMPL-22687/Epic-SIMPL-24060/README.md">SIMPL-24060</a> <b>Epic</b> · The Governance Authority evaluates the metadata quality of a Resource description</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14687/L2-SIMPL-22687/Epic-SIMPL-24060/Story-SIMPL-27899/README.md">SIMPL-27899</a> <b>User story</b> · Governance Authority evaluate metadata quality scores for submitted resource description · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14687/L2-SIMPL-22687/Epic-SIMPL-24060/Story-SIMPL-27901/README.md">SIMPL-27901</a> <b>User story</b> · Governance Authority assign metadata quality classifications to evaluation results · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14687/L2-SIMPL-22687/Epic-SIMPL-24060/Story-SIMPL-27904/README.md">SIMPL-27904</a> <b>User story</b> · Governance Authority store metadata quality assessment as related metadata · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-14687/L2-SIMPL-22688/README.md">SIMPL-22688</a> <b>L2</b> · The Governance Authority notifies the Provider about the metadata quality</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-14687/L2-SIMPL-22688/Epic-SIMPL-24062/README.md">SIMPL-24062</a> <b>Epic</b> · The Governance Authority notifies the Provider about metadata quality results</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14687/L2-SIMPL-22688/Epic-SIMPL-24062/Story-SIMPL-28001/README.md">SIMPL-28001</a> <b>User story</b> · Governance Authority and Provider access metadata quality assessment outcome through publication response · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-14687/L2-SIMPL-24049/README.md">SIMPL-24049</a> <b>L2</b> · The Governance Authority approves/rejects the metadata of a new resource description or a new version of a resource description</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-14687/L2-SIMPL-24049/Epic-SIMPL-24061/README.md">SIMPL-24061</a> <b>Epic</b> · The Governance Authority approves or rejects a Resource description based on metadata quality</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14687/L2-SIMPL-24049/Epic-SIMPL-24061/Story-SIMPL-27998/README.md">SIMPL-27998</a> <b>User story</b> · Catalogue validates against the Quality Assesment Record and decides the publication before storing self-description · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-14688/README.md">SIMPL-14688</a> <b>L1</b> · A Provider creates a new Resource description</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-14688/L2-SIMPL-14730/README.md">SIMPL-14730</a> <b>L2</b> · A provider retrieves a Resource type</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-14688/L2-SIMPL-14730/Epic-SIMPL-2285/README.md">SIMPL-2285</a> <b>Epic</b> · A Provider retrieves from the Governance Authority a list of published resource types</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14688/L2-SIMPL-14730/Epic-SIMPL-2285/Story-SIMPL-330/README.md">SIMPL-330</a> <b>User story</b> · [API] API for the Self-Description Tool · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14688/L2-SIMPL-14730/Epic-SIMPL-2285/Story-SIMPL-15867/README.md">SIMPL-15867</a> <b>User story</b> · [UI] A provider consults a list of published resource types in the resource description manager UI · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14688/L2-SIMPL-14730/Epic-SIMPL-2285/Story-SIMPL-16118/README.md">SIMPL-16118</a> <b>User story</b> · [API] A provider resource description manager retrieves a list of active schemas via API for the UI · <i>Developed</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-14688/L2-SIMPL-14730/Epic-SIMPL-19176/README.md">SIMPL-19176</a> <b>Epic</b> · A Provider retrieves from the Governance Authority the schema of a published resource type</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14688/L2-SIMPL-14730/Epic-SIMPL-19176/Story-SIMPL-20514/README.md">SIMPL-20514</a> <b>User story</b> · API for Schema Managament Webhook Notification and Trigger Schema Update · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14688/L2-SIMPL-14730/Epic-SIMPL-19176/Story-SIMPL-20613/README.md">SIMPL-20613</a> <b>User story</b> · [UI] A provider selects the Resource type in the UI · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14688/L2-SIMPL-14730/Epic-SIMPL-19176/Story-SIMPL-23442/README.md">SIMPL-23442</a> <b>User story</b> · [API] API for retrieving a specific schema version (schema-sync-adapter) · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14688/L2-SIMPL-14730/Epic-SIMPL-19176/Story-SIMPL-24335/README.md">SIMPL-24335</a> <b>User story</b> · [API] API for retrieving a specific schema version (sd-tooling-be) · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-14688/L2-SIMPL-14731/README.md">SIMPL-14731</a> <b>L2</b> · A Provider adds common metadata to a new Resource description</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-14688/L2-SIMPL-14731/Epic-SIMPL-8340/README.md">SIMPL-8340</a> <b>Epic</b> · A Provider defines the resource source address for resource sharing</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14688/L2-SIMPL-14731/Epic-SIMPL-8340/Story-SIMPL-10301/README.md">SIMPL-10301</a> <b>User story</b> · [UI] Viewing Resource Sharing Methods and Their Templates (Provider) · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14688/L2-SIMPL-14731/Epic-SIMPL-8340/Story-SIMPL-10562/README.md">SIMPL-10562</a> <b>User story</b> · [API] Extend the SD Tooling API for Retrieving Available Resource Sharing Methods and Templates (Provider) · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14688/L2-SIMPL-14731/Epic-SIMPL-8340/Story-SIMPL-12291/README.md">SIMPL-12291</a> <b>User story</b> · [API] Resource Source Address Validation Based on Resource Sharing Method and Provider Template · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14688/L2-SIMPL-14731/Epic-SIMPL-8340/Story-SIMPL-13565/README.md">SIMPL-13565</a> <b>User story</b> · [UI] Selecting, Filling, and Submitting the Resource Source Template (Provider) · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14688/L2-SIMPL-14731/Epic-SIMPL-8340/Story-SIMPL-13635/README.md">SIMPL-13635</a> <b>User story</b> · [API] Resource Source Address Validation Upon Provider Resource Submission · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14688/L2-SIMPL-14731/Epic-SIMPL-8340/Story-SIMPL-18360/README.md">SIMPL-18360</a> <b>User story</b> · Create Resource Address Template for eDelivery · <i>Developed</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-14688/L2-SIMPL-14731/Epic-SIMPL-15863/README.md">SIMPL-15863</a> <b>Epic</b> · A Provider adds common metadata to a new Resource description via UI</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14688/L2-SIMPL-14731/Epic-SIMPL-15863/Story-SIMPL-232/README.md">SIMPL-232</a> <b>User story</b> · [UI] Displaying Self-description Fields in the UI - SD Tool · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14688/L2-SIMPL-14731/Epic-SIMPL-15863/Story-SIMPL-18343/README.md">SIMPL-18343</a> <b>User story</b> · [UI] Provider adds metadata property groups to a new Resource description · <i>Developed</i></div>
</blockquote>
</details>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14688/L2-SIMPL-14731/Epic-SIMPL-25754/README.md">SIMPL-25754</a> <b>Epic</b> · A Provider defines the resource source address for resource sharing [Improvement]</div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-14688/L2-SIMPL-14732/README.md">SIMPL-14732</a> <b>L2</b> · A Provider adds resource type specific metadata to a new Resource description</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-14688/L2-SIMPL-14732/Epic-SIMPL-17409/README.md">SIMPL-17409</a> <b>Epic</b> · A Provider adds resource type specific metadata to a new Resource description via UI</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14688/L2-SIMPL-14732/Epic-SIMPL-17409/Story-SIMPL-18344/README.md">SIMPL-18344</a> <b>User story</b> · [UI] Add data resource type specific metadata · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14688/L2-SIMPL-14732/Epic-SIMPL-17409/Story-SIMPL-20969/README.md">SIMPL-20969</a> <b>User story</b> · [UI] Add application resource type specific metadata · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14688/L2-SIMPL-14732/Epic-SIMPL-17409/Story-SIMPL-21590/README.md">SIMPL-21590</a> <b>User story</b> · [UI] Add infrastructure resource type specific metadata · <i>Developed</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-14688/L2-SIMPL-14732/Epic-SIMPL-21309/README.md">SIMPL-21309</a> <b>Epic</b> · A Provider uploads a deployment script to a new infrastructure Resource description via UI</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14688/L2-SIMPL-14732/Epic-SIMPL-21309/Story-SIMPL-10289/README.md">SIMPL-10289</a> <b>User story</b> · [UI] Select Resource Type &quot;Infrastructure&quot; and Open Deployment Script Upload · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14688/L2-SIMPL-14732/Epic-SIMPL-21309/Story-SIMPL-13605/README.md">SIMPL-13605</a> <b>User story</b> · [UI] Upload Deployment Script in Popup Window · <i>Developed</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-14688/L2-SIMPL-14732/Epic-SIMPL-24800/README.md">SIMPL-24800</a> <b>Epic</b> · A Provider links a deployment script to a new infrastructure Resource description via UI</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14688/L2-SIMPL-14732/Epic-SIMPL-24800/Story-SIMPL-28293/README.md">SIMPL-28293</a> <b>User story</b> · [UI] Add infrastructure deployment script link · <i>Developed</i></div>
</blockquote>
</details>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14688/L2-SIMPL-14732/Epic-SIMPL-30016/README.md">SIMPL-30016</a> <b>Epic</b> · A Provider sets the VPN configuration for Agent-to-Agent data transfer via UI</div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-14688/L2-SIMPL-14733/README.md">SIMPL-14733</a> <b>L2</b> · A Provider assigns access policies to a new Resource description</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-14688/L2-SIMPL-14733/Epic-SIMPL-935/README.md">SIMPL-935</a> <b>Epic</b> · A Provider is supported in defining an access policy by a using policy template via API</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14688/L2-SIMPL-14733/Epic-SIMPL-935/Story-SIMPL-2938/README.md">SIMPL-2938</a> <b>User story</b> · API for Access Policy · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14688/L2-SIMPL-14733/Epic-SIMPL-935/Story-SIMPL-3546/README.md">SIMPL-3546</a> <b>User story</b> · [API] Access Policy multiple attributes per Permission · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14688/L2-SIMPL-14733/Epic-SIMPL-935/Story-SIMPL-31346/README.md">SIMPL-31346</a> <b>User story</b> · [API] Provider retrieves the list of access policy templates · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14688/L2-SIMPL-14733/Epic-SIMPL-935/Story-SIMPL-31347/README.md">SIMPL-31347</a> <b>User story</b> · [API] Provider retrieves the details of an access policy template · <i>Developed</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-14688/L2-SIMPL-14733/Epic-SIMPL-936/README.md">SIMPL-936</a> <b>Epic</b> · A Provider assigns access policies to a new resource description by using policy template via UI</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14688/L2-SIMPL-14733/Epic-SIMPL-936/Story-SIMPL-493/README.md">SIMPL-493</a> <b>User story</b> · UI for defining access policies · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14688/L2-SIMPL-14733/Epic-SIMPL-936/Story-SIMPL-2581/README.md">SIMPL-2581</a> <b>User story</b> · Define Access Policy for the SD-Schema · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14688/L2-SIMPL-14733/Epic-SIMPL-936/Story-SIMPL-3545/README.md">SIMPL-3545</a> <b>User story</b> · [UI] Access Policy multiple attributes per Permission · <i>In development</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14688/L2-SIMPL-14733/Epic-SIMPL-936/Story-SIMPL-31405/README.md">SIMPL-31405</a> <b>User story</b> · [UI] Provider selects an access policy template in the resource description wizard · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14688/L2-SIMPL-14733/Epic-SIMPL-936/Story-SIMPL-31406/README.md">SIMPL-31406</a> <b>User story</b> · [UI] Provider fills in the access policy template parameters in the resource description wizard · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14688/L2-SIMPL-14733/Epic-SIMPL-936/Story-SIMPL-31407/README.md">SIMPL-31407</a> <b>User story</b> · [UI] Provider sees inline validation feedback for access policy template parameters · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14688/L2-SIMPL-14733/Epic-SIMPL-936/Story-SIMPL-31433/README.md">SIMPL-31433</a> <b>User story</b> · [UI] Provider adds an access policy to a new Resource Description · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14688/L2-SIMPL-14733/Epic-SIMPL-936/Story-SIMPL-31703/README.md">SIMPL-31703</a> <b>User story</b> · [UI] Provider removes an access policy from the new resource description · <i>Developed</i></div>
</blockquote>
</details>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14688/L2-SIMPL-14733/Epic-SIMPL-29315/README.md">SIMPL-29315</a> <b>Epic</b> · A Provider adds a new access policy template</div>
<details>
<summary><a href="L1-SIMPL-14688/L2-SIMPL-14733/Epic-SIMPL-29973/README.md">SIMPL-29973</a> <b>Epic</b> · A Provider assigns access policies related to resource consent to a new resource description via UI</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14688/L2-SIMPL-14733/Epic-SIMPL-29973/Story-SIMPL-34175/README.md">SIMPL-34175</a> <b>User story</b> · [UI] Configure Resource Consent Access Policy for Resource Descriptions · <i>Planned</i></div>
</blockquote>
</details>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14688/L2-SIMPL-14733/Epic-SIMPL-29974/README.md">SIMPL-29974</a> <b>Epic</b> · A Provider assigns access policies related to contract consent to a new resource description via UI</div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-14688/L2-SIMPL-14734/README.md">SIMPL-14734</a> <b>L2</b> · A Provider assigns usage policies to a new Resource description</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-14688/L2-SIMPL-14734/Epic-SIMPL-960/README.md">SIMPL-960</a> <b>Epic</b> · A Provider is supported in defining a usage policy by using a policy template via API</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14688/L2-SIMPL-14734/Epic-SIMPL-960/Story-SIMPL-3241/README.md">SIMPL-3241</a> <b>User story</b> · API for Usage Policy · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14688/L2-SIMPL-14734/Epic-SIMPL-960/Story-SIMPL-31385/README.md">SIMPL-31385</a> <b>User story</b> · [API] Provider retrieves the list of usage policy templates · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14688/L2-SIMPL-14734/Epic-SIMPL-960/Story-SIMPL-31386/README.md">SIMPL-31386</a> <b>User story</b> · [API] Provider retrieves the details of a usage policy template · <i>Developed</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-14688/L2-SIMPL-14734/Epic-SIMPL-961/README.md">SIMPL-961</a> <b>Epic</b> · A Provider assigns usage policies to a new resource description by using policy template via UI</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14688/L2-SIMPL-14734/Epic-SIMPL-961/Story-SIMPL-424/README.md">SIMPL-424</a> <b>User story</b> · UI for definition of usage policies · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14688/L2-SIMPL-14734/Epic-SIMPL-961/Story-SIMPL-31452/README.md">SIMPL-31452</a> <b>User story</b> · [UI] Provider selects a usage policy template in the resource description wizard · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14688/L2-SIMPL-14734/Epic-SIMPL-961/Story-SIMPL-31453/README.md">SIMPL-31453</a> <b>User story</b> · [UI] Provider fills in the usage policy template parameters in the resource description wizard · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14688/L2-SIMPL-14734/Epic-SIMPL-961/Story-SIMPL-31454/README.md">SIMPL-31454</a> <b>User story</b> · [UI] Provider sees inline validation feedback for usage policy template parameters · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14688/L2-SIMPL-14734/Epic-SIMPL-961/Story-SIMPL-31455/README.md">SIMPL-31455</a> <b>User story</b> · [UI] Provider adds a usage policy to a new Resource Description · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14688/L2-SIMPL-14734/Epic-SIMPL-961/Story-SIMPL-31704/README.md">SIMPL-31704</a> <b>User story</b> · [UI] Provider removes a usage policy from the new resource description · <i>Developed</i></div>
</blockquote>
</details>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14688/L2-SIMPL-14734/Epic-SIMPL-28901/README.md">SIMPL-28901</a> <b>Epic</b> · A Provider defines a policy information point to monitor usage policies</div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14688/L2-SIMPL-14734/Epic-SIMPL-29331/README.md">SIMPL-29331</a> <b>Epic</b> · A Provider adds a new usage policy template</div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-14688/L2-SIMPL-14736/README.md">SIMPL-14736</a> <b>L2</b> · A Provider adds a set of contract clauses to a new resource description</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-14688/L2-SIMPL-14736/Epic-SIMPL-16251/README.md">SIMPL-16251</a> <b>Epic</b> · A Provider adds contract clauses to a new Resource description via UI</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14688/L2-SIMPL-14736/Epic-SIMPL-16251/Story-SIMPL-26472/README.md">SIMPL-26472</a> <b>User story</b> · A Provider adds a licence agreement to a new resource description via UI · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14688/L2-SIMPL-14736/Epic-SIMPL-16251/Story-SIMPL-28815/README.md">SIMPL-28815</a> <b>User story</b> · A Provider adds a billing schema to a new resource description via UI · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14688/L2-SIMPL-14736/Epic-SIMPL-16251/Story-SIMPL-28816/README.md">SIMPL-28816</a> <b>User story</b> · A Provider adds an SLA to a new resource description via UI · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14688/L2-SIMPL-14736/Epic-SIMPL-16251/Story-SIMPL-28846/README.md">SIMPL-28846</a> <b>User story</b> · Store uploaded Contract Clauses documents and generate hash metadata · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14688/L2-SIMPL-14736/Epic-SIMPL-16251/Story-SIMPL-29022/README.md">SIMPL-29022</a> <b>User story</b> · [API] - API to store Contract Clause document · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14688/L2-SIMPL-14736/Epic-SIMPL-16251/Story-SIMPL-29049/README.md">SIMPL-29049</a> <b>User story</b> · [API] - API to retrieve Contract Clause document (xfsc-adv-search) · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14688/L2-SIMPL-14736/Epic-SIMPL-16251/Story-SIMPL-29384/README.md">SIMPL-29384</a> <b>User story</b> · A Provider adds a generic contract clause to a new resource description via UI · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14688/L2-SIMPL-14736/Epic-SIMPL-16251/Story-SIMPL-33065/README.md">SIMPL-33065</a> <b>User story</b> · [UI] Enable Contract Clauses Document Download in SDTooling UI · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14688/L2-SIMPL-14736/Epic-SIMPL-16251/Story-SIMPL-33084/README.md">SIMPL-33084</a> <b>User story</b> · [UI] Enable Contract Clauses Document Download in CatalogueUI · <i>Developed</i></div>
</blockquote>
</details>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14688/L2-SIMPL-14736/Epic-SIMPL-28461/README.md">SIMPL-28461</a> <b>Epic</b> · A Provider defines an endpoint that serves as an information point to calculate the billing data</div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14688/L2-SIMPL-14736/Epic-SIMPL-28462/README.md">SIMPL-28462</a> <b>Epic</b> · A Provider defines an endpoint that serves as an information point to check the credit status of their usage contract</div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14688/L2-SIMPL-14736/Epic-SIMPL-29121/README.md">SIMPL-29121</a> <b>Epic</b> · A Provider defines an information point to monitor SLAs</div>
<details>
<summary><a href="L1-SIMPL-14688/L2-SIMPL-14736/Epic-SIMPL-29975/README.md">SIMPL-29975</a> <b>Epic</b> · A Provider adds a contract clauses related resource consent of the data resource to a new resource description via UI</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14688/L2-SIMPL-14736/Epic-SIMPL-29975/Story-SIMPL-34168/README.md">SIMPL-34168</a> <b>User story</b> · [UI] Add Resource Consent Contract Clause to Resource Description · <i>Planned</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14688/L2-SIMPL-14736/Epic-SIMPL-29975/Story-SIMPL-34485/README.md">SIMPL-34485</a> <b>User story</b> · [UI] Enable Consent Management Contract Clauses Document Download in SDTooling UI · <i>Planned</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-14688/L2-SIMPL-14736/Epic-SIMPL-29976/README.md">SIMPL-29976</a> <b>Epic</b> · A Provider adds a contract clauses related to the intended purpose of the data resource to a new resource description via UI</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14688/L2-SIMPL-14736/Epic-SIMPL-29976/Story-SIMPL-34169/README.md">SIMPL-34169</a> <b>User story</b> · [UI] Add Intended Purpose Contract Clause to Resource Description · <i>Planned</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14688/L2-SIMPL-14736/Epic-SIMPL-29976/Story-SIMPL-34486/README.md">SIMPL-34486</a> <b>User story</b> · [UI] Enable Consent Management Intended purpose Contract Clauses Document Download in SDTooling UI · <i>Planned</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-14688/L2-SIMPL-14736/Epic-SIMPL-29977/README.md">SIMPL-29977</a> <b>Epic</b> · A Provider adds contract clauses related to contract consent to a new resource description via UI</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14688/L2-SIMPL-14736/Epic-SIMPL-29977/Story-SIMPL-34170/README.md">SIMPL-34170</a> <b>User story</b> · [UI] Add Contract Consent Contract Clause to Resource Description · <i>Planned</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14688/L2-SIMPL-14736/Epic-SIMPL-29977/Story-SIMPL-34487/README.md">SIMPL-34487</a> <b>User story</b> · [UI] Enable Contract Consent Management Contract Clauses Document Download in SDTooling UI · <i>Planned</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-14688/L2-SIMPL-14736/Epic-SIMPL-30655/README.md">SIMPL-30655</a> <b>Epic</b> · A Provider adds contract clauses to a new Resource description via UI [Extension]</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14688/L2-SIMPL-14736/Epic-SIMPL-30655/Story-SIMPL-30657/README.md">SIMPL-30657</a> <b>User story</b> · A Provider removes contract clauses from a resource description via UI, when creating a new resource description · <i>Planned</i></div>
</blockquote>
</details>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-14699/README.md">SIMPL-14699</a> <b>L1</b> · A Provider requests the revocation of a Resource description</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-14699/L2-SIMPL-14639/README.md">SIMPL-14639</a> <b>L2</b> · A Provider requests the revocation of a resource description</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-14699/L2-SIMPL-14639/Epic-SIMPL-9764/README.md">SIMPL-9764</a> <b>Epic</b> · A Provider requests the revocation of a resource description via UI or API</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14699/L2-SIMPL-14639/Epic-SIMPL-9764/Story-SIMPL-19784/README.md">SIMPL-19784</a> <b>User story</b> · [UI] A Provider requests the revocation of a Resource description via UI · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14699/L2-SIMPL-14639/Epic-SIMPL-9764/Story-SIMPL-19785/README.md">SIMPL-19785</a> <b>User story</b> · [API] Provider requests the revocation of a Resource description via API (SD tooling) · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-14728/README.md">SIMPL-14728</a> <b>L1</b> · A Provider creates a new version of a Resource description</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-14728/L2-SIMPL-14738/README.md">SIMPL-14738</a> <b>L2</b> · A Provider updates the common metadata of a new version of a Resource description</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14728/L2-SIMPL-14738/Epic-SIMPL-12250/README.md">SIMPL-12250</a> <b>Epic</b> · A Provider updates the resource source address for resource sharing</div>
<details>
<summary><a href="L1-SIMPL-14728/L2-SIMPL-14738/Epic-SIMPL-18028/README.md">SIMPL-18028</a> <b>Epic</b> · A Provider updates common metadata of a new version of a  Resource description via UI</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14728/L2-SIMPL-14738/Epic-SIMPL-18028/Story-SIMPL-18683/README.md">SIMPL-18683</a> <b>User story</b> · [UI] Provider updates common metadata to a new version of Resource description · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14728/L2-SIMPL-14738/Epic-SIMPL-18028/Story-SIMPL-25147/README.md">SIMPL-25147</a> <b>User story</b> · [API] API for retrieving a resourceAddress info (EdcConnectorAdapter) · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14728/L2-SIMPL-14738/Epic-SIMPL-18028/Story-SIMPL-25148/README.md">SIMPL-25148</a> <b>User story</b> · [API] API for retrieving a resourceAddress info (sd-tooling-be) · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14728/L2-SIMPL-14738/Epic-SIMPL-18028/Story-SIMPL-25170/README.md">SIMPL-25170</a> <b>User story</b> · [UI] Retrieve resourceAddress info for updating/visualizing resource description · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14728/L2-SIMPL-14738/Epic-SIMPL-18028/Story-SIMPL-25713/README.md">SIMPL-25713</a> <b>User story</b> · [API] Implement API to atomically enrich and sign a resourceDescription (SD-Tooling)) · <i>Developed</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-14728/L2-SIMPL-14738/Epic-SIMPL-19293/README.md">SIMPL-19293</a> <b>Epic</b> · A Provider starts the creation of a new version of a Resource description via UI</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14728/L2-SIMPL-14738/Epic-SIMPL-19293/Story-SIMPL-21651/README.md">SIMPL-21651</a> <b>User story</b> · [UI] A Provider starts the creation of a new version of a Resource description via UI · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-14728/L2-SIMPL-14739/README.md">SIMPL-14739</a> <b>L2</b> · A Provider updates the resource type specific metadata of a new version of a Resource description</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-14728/L2-SIMPL-14739/Epic-SIMPL-18029/README.md">SIMPL-18029</a> <b>Epic</b> · A Provider updates the resource type specific metadata of a new version of a  Resource description via UI</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14728/L2-SIMPL-14739/Epic-SIMPL-18029/Story-SIMPL-18685/README.md">SIMPL-18685</a> <b>User story</b> · [UI] Update data resource type specific metadata to new RD version · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14728/L2-SIMPL-14739/Epic-SIMPL-18029/Story-SIMPL-20970/README.md">SIMPL-20970</a> <b>User story</b> · [UI] Update application resource type specific metadata to new RD version · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14728/L2-SIMPL-14739/Epic-SIMPL-18029/Story-SIMPL-21641/README.md">SIMPL-21641</a> <b>User story</b> · [UI] Update infrastructure resource type specific metadata to new RD version · <i>Developed</i></div>
</blockquote>
</details>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14728/L2-SIMPL-14739/Epic-SIMPL-21310/README.md">SIMPL-21310</a> <b>Epic</b> · A Provider updates the deployment script of a new version of an infrastructure Resource description via UI</div>
<details>
<summary><a href="L1-SIMPL-14728/L2-SIMPL-14739/Epic-SIMPL-24801/README.md">SIMPL-24801</a> <b>Epic</b> · A Provider updates the link to the deployment script in a new version of an infrastructure Resource description via UI</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14728/L2-SIMPL-14739/Epic-SIMPL-24801/Story-SIMPL-28325/README.md">SIMPL-28325</a> <b>User story</b> · [UI] Update infrastructure deployment script link · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-14728/L2-SIMPL-14740/README.md">SIMPL-14740</a> <b>L2</b> · A Provider updates the access policies of a new version of a Resource description</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-14728/L2-SIMPL-14740/Epic-SIMPL-4887/README.md">SIMPL-4887</a> <b>Epic</b> · A Provider updates the access policies of a new version of a Resource description by using policy templatesvia UI</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14728/L2-SIMPL-14740/Epic-SIMPL-4887/Story-SIMPL-31543/README.md">SIMPL-31543</a> <b>User story</b> · [UI] Provider sees the access policies carried over from the previous resource description version · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14728/L2-SIMPL-14740/Epic-SIMPL-4887/Story-SIMPL-31544/README.md">SIMPL-31544</a> <b>User story</b> · [UI] Provider selects an access policy template in the new resource description version wizard · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14728/L2-SIMPL-14740/Epic-SIMPL-4887/Story-SIMPL-31545/README.md">SIMPL-31545</a> <b>User story</b> · [UI] Provider fills in the access policy template parameters in the new resource description version wizard · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14728/L2-SIMPL-14740/Epic-SIMPL-4887/Story-SIMPL-31546/README.md">SIMPL-31546</a> <b>User story</b> · [UI] Provider removes an access policy from the new resource description version · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14728/L2-SIMPL-14740/Epic-SIMPL-4887/Story-SIMPL-31547/README.md">SIMPL-31547</a> <b>User story</b> · [UI] Provider saves the updated access policies on the new resource description version · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-14728/L2-SIMPL-14741/README.md">SIMPL-14741</a> <b>L2</b> · A Provider updates the usage policies of a new version of a Resource description</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-14728/L2-SIMPL-14741/Epic-SIMPL-18030/README.md">SIMPL-18030</a> <b>Epic</b> · A Provider updates the usage policies of a new version of a resource description by using policy template via UI</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14728/L2-SIMPL-14741/Epic-SIMPL-18030/Story-SIMPL-31575/README.md">SIMPL-31575</a> <b>User story</b> · [UI] Provider sees the usage policies carried over from the previous resource description version · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14728/L2-SIMPL-14741/Epic-SIMPL-18030/Story-SIMPL-31576/README.md">SIMPL-31576</a> <b>User story</b> · [UI] Provider selects a usage policy template in the new resource description version wizard · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14728/L2-SIMPL-14741/Epic-SIMPL-18030/Story-SIMPL-31577/README.md">SIMPL-31577</a> <b>User story</b> · [UI] Provider fills in the usage policy template parameters in the new resource description version wizard · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14728/L2-SIMPL-14741/Epic-SIMPL-18030/Story-SIMPL-31578/README.md">SIMPL-31578</a> <b>User story</b> · [UI] Provider removes a usage policy from the new resource description version · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14728/L2-SIMPL-14741/Epic-SIMPL-18030/Story-SIMPL-31579/README.md">SIMPL-31579</a> <b>User story</b> · [UI] Provider saves the updated usage policies on the new resource description version · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-14728/L2-SIMPL-14743/README.md">SIMPL-14743</a> <b>L2</b> · A Provider updates the set of contract clauses of a new version of a resource description</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-14728/L2-SIMPL-14743/Epic-SIMPL-16252/README.md">SIMPL-16252</a> <b>Epic</b> · A Provider updates the contract clauses, resulting in a new version of the resource description via UI</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14728/L2-SIMPL-14743/Epic-SIMPL-16252/Story-SIMPL-26274/README.md">SIMPL-26274</a> <b>User story</b> · A Provider updates the contract clauses, resulting in a new version of the resource description via UI · <i>Developed</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-14728/L2-SIMPL-14743/Epic-SIMPL-30635/README.md">SIMPL-30635</a> <b>Epic</b> · A Provider removes contract clauses from a resource description via UI, resulting in a new version of the resource description</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14728/L2-SIMPL-14743/Epic-SIMPL-30635/Story-SIMPL-30641/README.md">SIMPL-30641</a> <b>User story</b> · A Provider removes contract clauses from a resource description via UI, resulting in a new version of the resource description · <i>Planned</i></div>
</blockquote>
</details>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-14729/README.md">SIMPL-14729</a> <b>L1</b> · A Provider signs and submits a new Resource description or a new version of a Resource description</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-14729/L2-SIMPL-14745/README.md">SIMPL-14745</a> <b>L2</b> · A Provider signs and submits a new Resource description or a new version of a Resource description</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-14729/L2-SIMPL-14745/Epic-SIMPL-2282/README.md">SIMPL-2282</a> <b>Epic</b> · A Provider receives notifications about validation errors via UI or API</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14729/L2-SIMPL-14745/Epic-SIMPL-2282/Story-SIMPL-21642/README.md">SIMPL-21642</a> <b>User story</b> · [UI] A Provider views notifications about validation errors · <i>Developed</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-14729/L2-SIMPL-14745/Epic-SIMPL-2292/README.md">SIMPL-2292</a> <b>Epic</b> · A Provider signs and  submits a new Resource description or a new version of a Resource description</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14729/L2-SIMPL-14745/Epic-SIMPL-2292/Story-SIMPL-110/README.md">SIMPL-110</a> <b>User story</b> · Implement credential management logic · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14729/L2-SIMPL-14745/Epic-SIMPL-2292/Story-SIMPL-226/README.md">SIMPL-226</a> <b>User story</b> · Sign created json-ld document with a signer · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14729/L2-SIMPL-14745/Epic-SIMPL-2292/Story-SIMPL-228/README.md">SIMPL-228</a> <b>User story</b> · [UI] Create UI frontend for XFSC catalogue - Dialog add resource · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14729/L2-SIMPL-14745/Epic-SIMPL-2292/Story-SIMPL-233/README.md">SIMPL-233</a> <b>User story</b> · Interactively Create a Service Self-Description · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14729/L2-SIMPL-14745/Epic-SIMPL-2292/Story-SIMPL-241/README.md">SIMPL-241</a> <b>User story</b> · Deploy signer service · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14729/L2-SIMPL-14745/Epic-SIMPL-2292/Story-SIMPL-314/README.md">SIMPL-314</a> <b>User story</b> · [UI] User Interface for Sign created JSON-LD document · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14729/L2-SIMPL-14745/Epic-SIMPL-2292/Story-SIMPL-489/README.md">SIMPL-489</a> <b>User story</b> · Syntax Validation of Self-Description · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14729/L2-SIMPL-14745/Epic-SIMPL-2292/Story-SIMPL-1083/README.md">SIMPL-1083</a> <b>User story</b> · Simpl Self-Description Frontend · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14729/L2-SIMPL-14745/Epic-SIMPL-2292/Story-SIMPL-6287/README.md">SIMPL-6287</a> <b>User story</b> · Integrating the asset registering of the connector in to the published process of SD · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14729/L2-SIMPL-14745/Epic-SIMPL-2292/Story-SIMPL-15289/README.md">SIMPL-15289</a> <b>User story</b> · Automatically populate the provider id on the resource description · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14729/L2-SIMPL-14745/Epic-SIMPL-2292/Story-SIMPL-16825/README.md">SIMPL-16825</a> <b>User story</b> · [BE] Automatically populate the version number of a new resource description · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14729/L2-SIMPL-14745/Epic-SIMPL-2292/Story-SIMPL-24346/README.md">SIMPL-24346</a> <b>User story</b> · [BE] Automatically populate the version number of a new version of a resource description · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-21117/README.md">SIMPL-21117</a> <b>L1</b> · The Provider notifies Consumers about the revocation of a resource description</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-21117/L2-SIMPL-14642/README.md">SIMPL-14642</a> <b>L2</b> · A Provider notifies Consumers about the revocation of a resource description</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-21117/L2-SIMPL-14642/Epic-SIMPL-18026/README.md">SIMPL-18026</a> <b>Epic</b> · A Provider notifies Consumers about the revocation of a resource description</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-21117/L2-SIMPL-14642/Epic-SIMPL-18026/Story-SIMPL-19790/README.md">SIMPL-19790</a> <b>User story</b> · [API] A Provider notifies Consumers about revocation of Resource Description · <i>In development</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-21117/L2-SIMPL-14642/Epic-SIMPL-18026/Story-SIMPL-22586/README.md">SIMPL-22586</a> <b>User story</b> · [UI] Inform end user (provider) about successful revocation · <i>Planned</i></div>
</blockquote>
</details>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-21118/README.md">SIMPL-21118</a> <b>L1</b> · A Provider notifies Consumers about a new version of a Resource description</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-21118/L2-SIMPL-14755/README.md">SIMPL-14755</a> <b>L2</b> · A Provider notifies Consumers about a new version of a Resource description</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-21118/L2-SIMPL-14755/Epic-SIMPL-17521/README.md">SIMPL-17521</a> <b>Epic</b> · A Provider notifies Consumers about a new version of a Resource description</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-21118/L2-SIMPL-14755/Epic-SIMPL-17521/Story-SIMPL-21600/README.md">SIMPL-21600</a> <b>User story</b> · [BE] A Provider notifies Consumers about a new version of a Resource description · <i>In development</i></div>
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
