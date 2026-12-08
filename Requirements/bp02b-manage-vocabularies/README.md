> **Simpl-Open requirements.** [Requirements index](../README.md) · [PBI Browser](../pbi-browser.md#pbi-browser) · [Traceability Tree](../pbi-browser.md#traceability-tree)

<!--
key: SIMPL-18786
type: L0 Requirement
summary: BP02B - Manage vocabularies
status: Defined
priority: Low
published: "Yes"
requirement_type: [Functional]
requirement_version: "1.0"
children: [SIMPL-15931, SIMPL-15933, SIMPL-15934, SIMPL-15935, SIMPL-15936, SIMPL-15937, SIMPL-36391]
created: 2025-09-30
updated: 2026-12-01
-->

# BP02B - Manage vocabularies

> **Trace:** [Requirements](../README.md) › BP02B · SIMPL-18786 (L0)
>
> **L0 Requirement** · PUBLISHED IN WEB SITE: **Yes** · Requirement Type: **Functional**
>
> **See also:** [Business process description](business-process.md) · [Dynamic view](bp02b-dynamic-view.md)

<!-- field: description -->
## Description

Link BP02B: BP02B - Manage vocabularies - SIMPL - Confluence

---

<!-- field: linked_page -->
## BP02B - Manage vocabularies

##### Overview

![image-2025-8-21_16-47-30](media/BP02B__image-2025-8-21_16-47-30.png)

**Vocabulary Management** is part of BP02 – Set-up and configuration of data space Governance Authority process. It outlines the management of vocabularies within a data space, enabling **semantic interoperability** of data structures across domains and data providers. Vocabulary management governs the lifecycle of vocabularies native to the data space, while also enabling the registration and use of external vocabularies.

##### Actors

The following actors are involved:

- _Governance Authority_

##### Assumptions

The following assumptions are made:

- Vocabularies are managed by the _Governance Authority_ and centrally stored in the Vocabulary Hub. The DSSC specification link: [https://dssc.eu/space/BBE/178422433/Specifications+-+Data+Models#Vocabulary-hub](https://dssc.eu/space/BBE/178422433/Specifications+-+Data+Models#Vocabulary-hub).

- Providers can propose (e.g. via email) well-documented modifications to a vocabulary, including proposed metadata, rationale, and potential impact analysis, and suggest adjustments based on their expertise or requirements. Interactions with other data spaces (not part of this BP) can also trigger the need of vocabulary updates.
- External vocabularies - such as industry-standard or domain-specific ones, can be referenced within the data space. These vocabularies are not hosted by Simpl-Open by default but can be linked from authoritative external sources or uploaded if necessary. Simpl-Open does not have control over these external vocabularies. Any vocabulary not explicitly uploaded into Simpl-Open is considered external.

##### Prerequisites

The following prerequisites must be fulfilled:

- **Governance Authority setup:** the _Governance Authority_ must be setup before they can manage any vocabulary (Business Process 02A).
- **Governance Authority configure:** the _Governance Authority_ must be configured before they can manage any vocabulary (Business Process 02B).

##### Details

The following shows the detailed business process diagram and gives the step descriptions.

![image-2025-9-4_14-48-33](media/BP02B__image-2025-9-4_14-48-33.png){width=673}

**Trigger vocabulary management**

The Governance Authority reviews existing vocabularies and decides whether to create or import a new vocabulary, introduce a new version of an existing vocabulary, or deprecate an outdated one.

**BP02B.01 – Create new vocabulary**
The Governance Authority creates a new vocabulary (e.g., using RDF Schema or OWL). The new vocabulary is developed according to defined syntactic and structural rules, including metadata, which ensure consistency, compatibility, and proper validation across schemas.

**BP02B.02 – Validate vocabulary**
The vocabulary is verified through both syntax and semantic validation. While syntax validation is fully automated, semantic validation is performed through a combination of automated checks and manual review.

**BP02B.03 – Publish vocabulary**
Once successfully validated, the new or updated vocabulary is published, and the previous version is immediately marked as deprecated.

**BP02B.04 – Create new version of vocabulary**
The Governance Authority selects an existing vocabulary and creates a new version to incorporate changes, enhancements, or stakeholder input.

**BP02B.05 – Deprecate vocabulary version**

A vocabulary version is deprecated when it is no longer aligned with current business needs, has been replaced by an updated version, or is no longer applicable for future use.

Deprecation can occur in two scenarios:

1. Version Update: When a new or updated version of a vocabulary is published, the previous version is automatically deprecated. While deprecated, it remains accessible to support legacy schemas, ensuring system continuity and backward compatibility. Access to deprecated versions is maintained either indefinitely or according to a defined sunset policy, depending on governance decisions.

1. Full Vocabulary Deprecation: In cases where the entire vocabulary is deemed obsolete or irrelevant to ongoing business processes, all versions of that vocabulary are deprecated. This means it is no longer recommended for use in any context, and future schema development should not reference it.

Important Note:
Deprecation does not mean deletion. Deprecated vocabularies remain available for reference and maintenance of existing implementations. However, they are no longer recommended for use in new development or integration efforts.

**BP02B.06 – Send validation notification**
Simpl-Open sends a report to the Governance Authority highlighting any validation issues detected in the vocabulary.

**Outcomes**

- **Vocabulary version published, updated or deprecated:** A new or updated vocabulary is provided to support semantic schema validation. Over time, an older vocabulary version may be deprecated when it is replaced by a newer version.

- **Report related to invalid vocabulary sent:** Simpl-Open sends a report to the Governance Authority detailing any validation issues found in the vocabulary. If issues are present, the vocabulary is not published or updated.

---

<!-- field: relations -->
## Relations

**Children**

- 🔗 [SIMPL-15931 - The Governance Authority consults vocabularies](L1-SIMPL-15931/README.md) (L1 Requirement)
- 🔗 [SIMPL-15933 - The Governance Authority creates a new vocabulary](L1-SIMPL-15933/README.md) (L1 Requirement)
- 🔗 [SIMPL-15934 - The Governance Authority creates a new version of a vocabulary](L1-SIMPL-15934/README.md) (L1 Requirement)
- 🔗 [SIMPL-15935 - The Governance Authority deprecates a vocabulary](L1-SIMPL-15935/README.md) (L1 Requirement)
- 🔗 [SIMPL-15936 - The Governance Authority validates a new vocabulary or a new version of a vocabulary](L1-SIMPL-15936/README.md) (L1 Requirement)
- 🔗 [SIMPL-15937 - The Governance Authority publishes a new vocabulary or a new version of a vocabulary](L1-SIMPL-15937/README.md) (L1 Requirement)
- 🔗 [SIMPL-36391 - Simpl-Open provides the default vocabularies required for schema validation](L1-SIMPL-36391/README.md) (L1 Requirement)

## What this folder holds

This page is the L0 item SIMPL-18786, which stands for the business process. Under it are 7 high-level requirements (L1), each with its detailed requirements (L2), the Epics that deliver them and the user stories that build them. In total **71 items:** 1 L0, 7 L1, 14 L2, 16 Epic, 33 User story.

| L1 | High-level requirement | Items under it |
| --- | --- | --- |
| [SIMPL-15931](L1-SIMPL-15931/README.md) | The Governance Authority consults vocabularies | 15 |
| [SIMPL-15933](L1-SIMPL-15933/README.md) | The Governance Authority creates a new vocabulary | 5 |
| [SIMPL-15934](L1-SIMPL-15934/README.md) | The Governance Authority creates a new version of a vocabulary | 4 |
| [SIMPL-15935](L1-SIMPL-15935/README.md) | The Governance Authority deprecates a vocabulary | 10 |
| [SIMPL-15936](L1-SIMPL-15936/README.md) | The Governance Authority validates a new vocabulary or a new version of a vocabulary | 15 |
| [SIMPL-15937](L1-SIMPL-15937/README.md) | The Governance Authority publishes a new vocabulary or a new version of a vocabulary | 11 |
| [SIMPL-36391](L1-SIMPL-36391/README.md) | Simpl-Open provides the default vocabularies required for schema validation | 3 |

## Tree

Every item, with its level and title. Expand an item to see what is under it. User stories also show how far their development is: Planned, In development or Developed.

<details open>
<summary><a href="README.md">SIMPL-18786</a> <b>L0</b> · BP02B - Manage vocabularies</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-15931/README.md">SIMPL-15931</a> <b>L1</b> · The Governance Authority consults vocabularies</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-15931/L2-SIMPL-16001/README.md">SIMPL-16001</a> <b>L2</b> · The Governance Authority consults an overview of the existing vocabularies</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-15931/L2-SIMPL-16001/Epic-SIMPL-16591/README.md">SIMPL-16591</a> <b>Epic</b> · The Governance Authority consults an overview of vocabularies via the UI and API</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-15931/L2-SIMPL-16001/Epic-SIMPL-16591/Story-SIMPL-18161/README.md">SIMPL-18161</a> <b>User story</b> · View All vocabularies and their definitions via UI · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-15931/L2-SIMPL-16001/Epic-SIMPL-16591/Story-SIMPL-18162/README.md">SIMPL-18162</a> <b>User story</b> · Retrieve metadata of all vocabularies via API · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-15931/L2-SIMPL-16001/Epic-SIMPL-16591/Story-SIMPL-18163/README.md">SIMPL-18163</a> <b>User story</b> · Sort and filter vocabulary list via UI · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-15931/L2-SIMPL-16001/Epic-SIMPL-16591/Story-SIMPL-18164/README.md">SIMPL-18164</a> <b>User story</b> · Apply filters and sorting via vocabulary list API · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-15931/L2-SIMPL-16809/README.md">SIMPL-16809</a> <b>L2</b> · The Governance Authority consults a vocabulary</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-15931/L2-SIMPL-16809/Epic-SIMPL-16581/README.md">SIMPL-16581</a> <b>Epic</b> · The Governance Authority retrieves details of a vocabulary via UI and API</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-15931/L2-SIMPL-16809/Epic-SIMPL-16581/Story-SIMPL-18165/README.md">SIMPL-18165</a> <b>User story</b> · Download and view full details of the newest vocabulary version in the UI · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-15931/L2-SIMPL-16809/Epic-SIMPL-16581/Story-SIMPL-18166/README.md">SIMPL-18166</a> <b>User story</b> · Retrieve full details of a vocabulary version via API · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-15931/L2-SIMPL-16809/Epic-SIMPL-16581/Story-SIMPL-18452/README.md">SIMPL-18452</a> <b>User story</b> · Download and view full details of all vocabulary versions in the UI · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-15931/L2-SIMPL-16810/README.md">SIMPL-16810</a> <b>L2</b> · The Governance Authority consults the version history of a vocabulary</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-15931/L2-SIMPL-16810/Epic-SIMPL-16584/README.md">SIMPL-16584</a> <b>Epic</b> · The Governance Authority consults the version history of a vocabulary via UI and API</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-15931/L2-SIMPL-16810/Epic-SIMPL-16584/Story-SIMPL-18167/README.md">SIMPL-18167</a> <b>User story</b> · View version history of a vocabulary in the UI · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-15931/L2-SIMPL-16810/Epic-SIMPL-16584/Story-SIMPL-18168/README.md">SIMPL-18168</a> <b>User story</b> · Retrieve version history of a vocabulary via API · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-15933/README.md">SIMPL-15933</a> <b>L1</b> · The Governance Authority creates a new vocabulary</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-15933/L2-SIMPL-16004/README.md">SIMPL-16004</a> <b>L2</b> · The Governance Authority creates a new vocabulary</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-15933/L2-SIMPL-16004/Epic-SIMPL-16592/README.md">SIMPL-16592</a> <b>Epic</b> · The Governance Authority creates a new vocabulary via UI or API</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-15933/L2-SIMPL-16004/Epic-SIMPL-16592/Story-SIMPL-393/README.md">SIMPL-393</a> <b>User story</b> · Provide CPS (Core Public Services) vocabulary · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-15933/L2-SIMPL-16004/Epic-SIMPL-16592/Story-SIMPL-18169/README.md">SIMPL-18169</a> <b>User story</b> · Create a new vocabulary via UI · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-15933/L2-SIMPL-16004/Epic-SIMPL-16592/Story-SIMPL-18170/README.md">SIMPL-18170</a> <b>User story</b> · Create a new vocabulary via API · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-15934/README.md">SIMPL-15934</a> <b>L1</b> · The Governance Authority creates a new version of a vocabulary</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-15934/L2-SIMPL-16006/README.md">SIMPL-16006</a> <b>L2</b> · The Governance Authority creates a new version of a vocabulary</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-15934/L2-SIMPL-16006/Epic-SIMPL-17723/README.md">SIMPL-17723</a> <b>Epic</b> · The Governance Authority creates a new version of a vocabulary via UI and API</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-15934/L2-SIMPL-16006/Epic-SIMPL-17723/Story-SIMPL-18172/README.md">SIMPL-18172</a> <b>User story</b> · Create a new version of a vocabulary via UI · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-15934/L2-SIMPL-16006/Epic-SIMPL-17723/Story-SIMPL-18173/README.md">SIMPL-18173</a> <b>User story</b> · Create a new version of a vocabulary via API · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-15935/README.md">SIMPL-15935</a> <b>L1</b> · The Governance Authority deprecates a vocabulary</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-15935/L2-SIMPL-16009/README.md">SIMPL-16009</a> <b>L2</b> · The Governance Authority deprecates a vocabulary</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-15935/L2-SIMPL-16009/Epic-SIMPL-16631/README.md">SIMPL-16631</a> <b>Epic</b> · The Governance Authority deprecates a vocabulary via UI and API</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-15935/L2-SIMPL-16009/Epic-SIMPL-16631/Story-SIMPL-18174/README.md">SIMPL-18174</a> <b>User story</b> · Update vocabulary status via UI · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-15935/L2-SIMPL-16009/Epic-SIMPL-16631/Story-SIMPL-18175/README.md">SIMPL-18175</a> <b>User story</b> · Update vocabulary status via API · <i>Developed</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-15935/L2-SIMPL-16009/Epic-SIMPL-17768/README.md">SIMPL-17768</a> <b>Epic</b> · The Governance Authority retains deprecated vocabularies for referencing</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-15935/L2-SIMPL-16009/Epic-SIMPL-17768/Story-SIMPL-18176/README.md">SIMPL-18176</a> <b>User story</b> · Access deprecated vocabulary versions in UI · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-15935/L2-SIMPL-16009/Epic-SIMPL-17768/Story-SIMPL-18177/README.md">SIMPL-18177</a> <b>User story</b> · Access deprecated vocabulariy versions via API · <i>Developed</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-15935/L2-SIMPL-16009/Epic-SIMPL-17812/README.md">SIMPL-17812</a> <b>Epic</b> · The Governance Authority discourages use of deprecated vocabularies</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-15935/L2-SIMPL-16009/Epic-SIMPL-17812/Story-SIMPL-18178/README.md">SIMPL-18178</a> <b>User story</b> · Warning on deprecated vocabularies in Vocabulary Management UI · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-15935/L2-SIMPL-16009/Epic-SIMPL-17812/Story-SIMPL-18559/README.md">SIMPL-18559</a> <b>User story</b> · Warning on deprecated vocabulary versions in Vocabulary History UI · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-15936/README.md">SIMPL-15936</a> <b>L1</b> · The Governance Authority validates a new vocabulary or a new version of a vocabulary</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-15936/L2-SIMPL-16011/README.md">SIMPL-16011</a> <b>L2</b> · The Governance Authority validates the syntax of a new vocabulary or a new version of a vocabulary</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-15936/L2-SIMPL-16011/Epic-SIMPL-16634/README.md">SIMPL-16634</a> <b>Epic</b> · The Governance Authority validates the syntax and structural integrity of vocabularies</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-15936/L2-SIMPL-16011/Epic-SIMPL-16634/Story-SIMPL-18180/README.md">SIMPL-18180</a> <b>User story</b> · Validate vocabulary syntax and structure via UI · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-15936/L2-SIMPL-16011/Epic-SIMPL-16634/Story-SIMPL-18181/README.md">SIMPL-18181</a> <b>User story</b> · Validate vocabulary syntax via API · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-15936/L2-SIMPL-16016/README.md">SIMPL-16016</a> <b>L2</b> · The Governance Authority receives a notification about vocabulary validation errors</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-15936/L2-SIMPL-16016/Epic-SIMPL-16628/README.md">SIMPL-16628</a> <b>Epic</b> · The Governance Authority receives a vocabulary validation report</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-15936/L2-SIMPL-16016/Epic-SIMPL-16628/Story-SIMPL-18193/README.md">SIMPL-18193</a> <b>User story</b> · Receive vocabulary validation report via UI · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-15936/L2-SIMPL-16016/Epic-SIMPL-16628/Story-SIMPL-18194/README.md">SIMPL-18194</a> <b>User story</b> · Receive vocabulary validation report via API · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-15936/L2-SIMPL-17527/README.md">SIMPL-17527</a> <b>L2</b> · The Governance Authority validates the semantics of a new vocabulary or a new version of a vocabulary</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-15936/L2-SIMPL-17527/Epic-SIMPL-17532/README.md">SIMPL-17532</a> <b>Epic</b> · The Governance Authority validates the semantic correctness of vocabularies</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-15936/L2-SIMPL-17527/Epic-SIMPL-17532/Story-SIMPL-18182/README.md">SIMPL-18182</a> <b>User story</b> · Validate vocabulary semantics via UI · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-15936/L2-SIMPL-17527/Epic-SIMPL-17532/Story-SIMPL-18183/README.md">SIMPL-18183</a> <b>User story</b> · Validate vocabulary semantics via API · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-15936/L2-SIMPL-17528/README.md">SIMPL-17528</a> <b>L2</b> · The Governance Authority verifies the status of the vocabularies used to create a new vocabulary or a new version of a vocabulary</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-15936/L2-SIMPL-17528/Epic-SIMPL-16841/README.md">SIMPL-16841</a> <b>Epic</b> · The Governance Authority validates the status of vocabularies used in creation of new vocabulary version</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-15936/L2-SIMPL-17528/Epic-SIMPL-16841/Story-SIMPL-18184/README.md">SIMPL-18184</a> <b>User story</b> · Automatic check for deprecated vocabularies during new version creation in UI · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-15937/README.md">SIMPL-15937</a> <b>L1</b> · The Governance Authority publishes a new vocabulary or a new version of a vocabulary</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-15937/L2-SIMPL-16014/README.md">SIMPL-16014</a> <b>L2</b> · The Governance Authority publishes a new vocabulary or a new version of a vocabulary</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-15937/L2-SIMPL-16014/Epic-SIMPL-16625/README.md">SIMPL-16625</a> <b>Epic</b> · The Governance Authority publishes a validated vocabulary</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-15937/L2-SIMPL-16014/Epic-SIMPL-16625/Story-SIMPL-18186/README.md">SIMPL-18186</a> <b>User story</b> · Automatic publication of vocabularies UI · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-15937/L2-SIMPL-16014/Epic-SIMPL-16625/Story-SIMPL-18187/README.md">SIMPL-18187</a> <b>User story</b> · Publish vocabulary via API · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-15937/L2-SIMPL-17391/README.md">SIMPL-17391</a> <b>L2</b> · The Governance Authority versions a new vocabulary or a new version of a vocabulary</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-15937/L2-SIMPL-17391/Epic-SIMPL-17432/README.md">SIMPL-17432</a> <b>Epic</b> · The Governance Authority assigns a version to a vocabulary during publication</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-15937/L2-SIMPL-17391/Epic-SIMPL-17432/Story-SIMPL-18189/README.md">SIMPL-18189</a> <b>User story</b> · Automatic versioning of vocabularies via UI · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-15937/L2-SIMPL-17391/Epic-SIMPL-17432/Story-SIMPL-18190/README.md">SIMPL-18190</a> <b>User story</b> · Automatic versioning of vocabularies via API · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-15937/L2-SIMPL-17392/README.md">SIMPL-17392</a> <b>L2</b> · The Governance Authority deprecates the previously published version of a vocabulary</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-15937/L2-SIMPL-17392/Epic-SIMPL-17435/README.md">SIMPL-17435</a> <b>Epic</b> · The Governance Authority deprecates previous versions of vocabularies</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-15937/L2-SIMPL-17392/Epic-SIMPL-17435/Story-SIMPL-18191/README.md">SIMPL-18191</a> <b>User story</b> · Automatic deprecation of previous vocabulary version UI · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-36391/README.md">SIMPL-36391</a> <b>L1</b> · Simpl-Open provides the default vocabularies required for schema validation</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-36391/L2-SIMPL-36392/README.md">SIMPL-36392</a> <b>L2</b> · Simpl-Open loads its default vocabulary bundle into Vocabulary Manager at startup</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-36391/L2-SIMPL-36392/Epic-SIMPL-36370/README.md">SIMPL-36370</a> <b>Epic</b> · Automatic loading of the default vocabularies into Vocabulary Manager at startup</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-36391/L2-SIMPL-36392/Epic-SIMPL-36370/Story-SIMPL-36435/README.md">SIMPL-36435</a> <b>User story</b> · Default DCAT-AP vocabularies are available after deployment · <i>Planned</i></div>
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
