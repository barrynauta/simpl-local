> **Simpl-Open requirements.** [Requirements index](../README.md) · [PBI Browser](../pbi-browser.md#pbi-browser) · [Traceability Tree](../pbi-browser.md#traceability-tree)

<!--
key: SIMPL-10769
type: L0 Requirement
summary: "BP06 – Consumer searches resources in data space catalogues"
status: In Progress
priority: Low
impact_on: Business
published: "Yes"
requirement_type: [Functional]
requirement_version: "1.0"
children: [SIMPL-1329, SIMPL-4492, SIMPL-23878, SIMPL-28853, SIMPL-28854, SIMPL-28855, SIMPL-28856]
created: 2025-02-26
updated: 2026-12-03
-->

# BP06 – Consumer searches resources in data space catalogues

> **Trace:** [Requirements](../README.md) › BP06 · SIMPL-10769 (L0)
>
> **L0 Requirement** · PUBLISHED IN WEB SITE: **Yes** · Requirement Type: **Functional** · Impact on: **Business**
>
> **See also:** [Business process description](business-process.md) · [Dynamic view](bp06-dynamic-view.md)

<!-- field: description -->
## Description

Link BP06: BP06 – Consumer searches resources in data space catalogues - SIMPL - Confluence

---

<!-- field: linked_page -->
## BP06 – Consumer searches resources in data space catalogues

##### Summary of changes

| | | | | | |
| --- | --- | --- | --- | --- | --- |
| ID | Roadmap item | Version | Change | Details | Status |
| C1 | General revision BP06 REQ - Requirements rearrangement | 1.0 | Following step description is updated: BP06.01 Search in data space catalogue BP06.05 Access the filtered search results and select one or more resources Following step description is removed: BP06.04 Conduct a quality rating of the resource | Details&gt;BP06.01&gt;step updated Details&gt;BP06.05&gt;step updated Details&gt;BP06.04 (Conduct a quality rating of the resources) &gt;step removed | APPROVED |
| C2 | R25 | 1.0 | BP steps for federated search added | Details Diagram updated BP06.03 updated to distinguish between federated and non-federated search BP steps added (BP06.05-06.11) | APPROVED |
| C3 | R25 | 1.0 | BP step access policy specifies that it is about discovery access policies | Details&gt;BP06.02&gt;step updated | APPROVED |

##### Overview

![BP06 High Level - Consumers search resources on dataspace's Catalogues](media/BP06__High-Level-Consumers-search-resources-on-dataspace-s-Catalogues.bmp){width=432}

This business process covers the situation where a data space _Consumer_ can search resources in the catalogue of one or multiple data spaces. Within the process the _Consumer_ can search for resource descriptions, which can refer to data, application, or infrastructure resources. There are three types of ‘search’ available: quick search, federated search, and advanced search.

- **Quick search:** Use one or multiple search terms that are matched against any field in the resource description.
- **Federated search:** Perform searches across multiple data spaces simultaneously.
- **Advanced search:** Specify values for one or more attributes of the resource description to refine the search results.

It includes the following main steps:

- **Search in data space catalogues:** The _Consumer_ initiates a search in the data space catalogue using either a quick search, advanced search, or a federated search (searching multiple data space catalogues at once) within the same or another data space. To achieve this, the _Consumer_ inputs the search terms relevant to their intended search.
- **Execute query:** The _Governance Authority_ finds resource description matching the provided search terms within the data space's own catalogue or, in case of the federated search, within data space catalogues shared by other data spaces.
- **Access the filtered search results and select one or more resources:** The _Governance Authority_ provides the filtered search results to the participant’s system, showing only the resource description they are permitted to access. The results of the search are available to the _Consumer_, who can access and display the details of selected resource descriptions.

##### Actors

The following actors are involved:

- _Governance Authority_
- _Consumer_

##### Assumptions

The following assumptions are made:

- There is a mechanism in place to perform a quality rating of the resources based on its predefined quality rules.

##### Prerequisites

The following prerequisites must be met to enable the process to occur:

- **Dataspace is configured:** The _Governance Authority_ has configured the catalogue with the corresponding vocabulary and schemas to have the general structure of a resource description, contract clauses, and other vital components (Business Process 2).
- **Consumer onboarded:** Before the _Consumer_ can consume any resources to a data space they should have successfully completed the onboarding business process (Business Process 3A).
- **End-User authenticated & authorised:** The _End-User_ is authenticated and has the appropriate role and permissions to perform the steps in the process (Business Process 3B).

##### Details

The following shows the detailed business process diagram and gives the step descriptions.

[image: BP06 - Detailed View - Consumer searches resources in data space catalogues.bmp]

**Trigger resource search in data space catalogues**

The _Consumer_ initiates the search in data space catalogues.

**BP06.01 Search in data space catalogues**

The _Consumer_ initiates a search in the data space catalogue using either a quick search, advanced search, or a federated search (searching multiple data space catalogues at once) within the same or another data space. To achieve this, the _Consumer_ inputs the search terms relevant to their intended search and optionally a filter related to metadata quality classification.

**BP06.02 Add access policy filter parameters for a Consumer from own data space**

The query is enriched to filter on resource descriptions whose discovery access policies permit their discovery by the _Consumer_ (and potentially the specific _End-User_ of the _Consumer_ from the own data space). The filtering applies for the data spaces's own catalogue.

**BP06.03 Execute query for a Consumer of own data space**

The _Governance Authority_ finds resource descriptions matching the provided search terms within the data space's own catalogues.

**BP06.04 Access the filtered search results and select one or more resources**

The _Consumer_ accesses the resource descriptions returned for the search:

- If the C_onsumer_ has chosen to search only own catalogues of a data space, the _Governance Authority_ provides resource descriptions only from its own catalogues to the _Consumer._ The results include the metadata quality of the resource.
- If the _Consumer_ has chosen to search only one or more federated catalogues of other data spaces, the _Governance Authority_ provides resource descriptions only from the selected federated catalogue or catalogues to the _Consumer._
- If the _Consumer_ has chosen to search both own and federated catalogues across data spaces, the search results from both own and federated catalogues are returned to the _Consumer._ The results include the metadata quality of the resource only if the resource is from an own catalogue.

The search results are available to the _Consumer,_ who can access and display the details of selected resource descriptions.

**BP06.05 Search one or more federated catalogues of a trustor data space**

The _Trusted Governance Authority_ identifies the _Trustor Governance Authorities_ of the selected federated catalogues, enriches the search request with the _Consumer's_ identity attribute parameters and forwards the search request to each _Trustor Governance Authorities._

**BP06.06 Handle a search from a trusted data space**

The _Trustor Governance Authority_ receives a search request from a _Trusted Governance Authority_ and maps the _Consumer's_ identity attributes received by the _Trusted Governance Authority_ against the agreed federated attribute mapping.

The federated search mechanism follows a single-hop federation model. Therefore, a _Trustor Governance Authority_ does not forward the received search request to another _Governance Authority_ or _Trusted Governance Authority_.

**BP06.07 Add access policy filter using the mapped attributes**

The query is enriched to filter on resource descriptions whose discovery access policies permit their discovery by the _Consumer_ (and potentially the specific _End-User_ of the _Consumer_) of the trusted data space (hence considering the mapped identity attributes).

**BP06.08 Execute query for a Consumer of a trusted data spaces**

The _Trustor Governance Authority_ finds resource descriptions matching the provided search terms within the catalogues of the data space for a _Consumer_ of a trusted data space.

**BP06.09 Forward search results to a trusted data space**

The _Trustor Governance Authority_ provides the filtered search results to the _Trusted Governance Authority_ that had forwarded the query.

**BP06.10 Receive search results from a trustor data space**

The _Trusted Governance Authority_ receives the results for a forwarded search request from a _Trustor Governance Authority_.

**BP06.11 Collect and provide resources**

The _Governance Authority_ collects the filtered resource descriptions from its own catalogues and from the federated catalogues across other data spaces. These resource descriptions are provided together to the _Consumer_ that initiated the search.

**Outcome**

- **Resources selected for review:** The _Consumer_ accesses and can consult the usage contract template identifying the terms and conditions related to the use of selected resource it has discovered in the data space catalogues. The _Consumer_ then decides whether or not to consume the resource that is offered by the _Provider_ (Business Process 8, 9A & 9B). In case a contract is required for the consumption of a resource and not already in place, the _Consumer_ and _Provider_ establish a usage contract _(_ Business Process 7).

---

<!-- field: relations -->
## Relations

**Children**

- 🔗 [SIMPL-1329 - A Consumer searches resources in the catalogues of a data space](L1-SIMPL-1329/README.md) (L1 Requirement)
- 🔗 [SIMPL-4492 - A Consumer consults the returned resources of a search request](L1-SIMPL-4492/README.md) (L1 Requirement)
- 🔗 [SIMPL-23878 - A Governance Authority provides resource descriptions matching a search request from own catalogues](L1-SIMPL-23878/README.md) (L1 Requirement)
- 🔗 [SIMPL-28853 - A Trusted Governance Authority forwards a search request to a federated data space](L1-SIMPL-28853/README.md) (L1 Requirement)
- 🔗 [SIMPL-28854 - A Trustor Governance Authority receives a search request from a trusted data space](L1-SIMPL-28854/README.md) (L1 Requirement)
- 🔗 [SIMPL-28855 - A Trustor Governance Authority provides the results for a search request to a trusted data space](L1-SIMPL-28855/README.md) (L1 Requirement)
- 🔗 [SIMPL-28856 - A Governance Authority provides resources](L1-SIMPL-28856/README.md) (L1 Requirement)

## What this folder holds

This page is the L0 item SIMPL-10769, which stands for the business process. Under it are 7 high-level requirements (L1), each with its detailed requirements (L2), the Epics that deliver them and the user stories that build them. In total **94 items:** 1 L0, 7 L1, 17 L2, 23 Epic, 46 User story.

| L1 | High-level requirement | Items under it |
| --- | --- | --- |
| [SIMPL-1329](L1-SIMPL-1329/README.md) | A Consumer searches resources in the catalogues of a data space | 23 |
| [SIMPL-4492](L1-SIMPL-4492/README.md) | A Consumer consults the returned resources of a search request | 35 |
| [SIMPL-23878](L1-SIMPL-23878/README.md) | A Governance Authority provides resource descriptions matching a search request from own catalogues | 11 |
| [SIMPL-28853](L1-SIMPL-28853/README.md) | A Trusted Governance Authority forwards a search request to a federated data space | 3 |
| [SIMPL-28854](L1-SIMPL-28854/README.md) | A Trustor Governance Authority receives a search request from a trusted data space | 8 |
| [SIMPL-28855](L1-SIMPL-28855/README.md) | A Trustor Governance Authority provides the results for a search request to a trusted data space | 3 |
| [SIMPL-28856](L1-SIMPL-28856/README.md) | A Governance Authority provides resources | 3 |

## Tree

Every item, with its level and title. Expand an item to see what is under it. User stories also show how far their development is: Planned, In development or Developed.

<details open>
<summary><a href="README.md">SIMPL-10769</a> <b>L0</b> · BP06 – Consumer searches resources in data space catalogues</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-1329/README.md">SIMPL-1329</a> <b>L1</b> · A Consumer searches resources in the catalogues of a data space</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-1329/L2-SIMPL-469/README.md">SIMPL-469</a> <b>L2</b> · A Consumer searches resource descriptions in the catalogues of a data space using quick search</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1329/L2-SIMPL-469/Epic-SIMPL-25070/README.md">SIMPL-25070</a> <b>Epic</b> · A Consumer selects one or more catalogues of the data space for quick search via a UI or API</div>
<details>
<summary><a href="L1-SIMPL-1329/L2-SIMPL-469/Epic-SIMPL-25072/README.md">SIMPL-25072</a> <b>Epic</b> · A Consumer selects a the metadata quality score range for quick search via a UI or API</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1329/L2-SIMPL-469/Epic-SIMPL-25072/Story-SIMPL-28428/README.md">SIMPL-28428</a> <b>User story</b> · [API] Consumer use quick search with quality filter (minimum score and classification) · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1329/L2-SIMPL-469/Epic-SIMPL-25072/Story-SIMPL-29292/README.md">SIMPL-29292</a> <b>User story</b> · [UI] Provider use quick search with quality filter (minimum score and classification) · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1329/L2-SIMPL-469/Epic-SIMPL-25072/Story-SIMPL-30598/README.md">SIMPL-30598</a> <b>User story</b> · [API] Provider use quick search with quality filter (minimum score and classification)(xfsc-adv-search) · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-1329/L2-SIMPL-1719/README.md">SIMPL-1719</a> <b>L2</b> · A Consumer searches resources in the catalogues of a data space using advanced search</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-1329/L2-SIMPL-1719/Epic-SIMPL-25075/README.md">SIMPL-25075</a> <b>Epic</b> · A Consumer selects a the metadata quality score range for advanced search via a UI or API</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1329/L2-SIMPL-1719/Epic-SIMPL-25075/Story-SIMPL-29291/README.md">SIMPL-29291</a> <b>User story</b> · [API] Consumer use advanced search with quality filter (minimum score and classification) · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1329/L2-SIMPL-1719/Epic-SIMPL-25075/Story-SIMPL-29293/README.md">SIMPL-29293</a> <b>User story</b> · [UI] Provider use advanced search with quality filter (minimum score and classification) · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1329/L2-SIMPL-1719/Epic-SIMPL-25075/Story-SIMPL-30600/README.md">SIMPL-30600</a> <b>User story</b> · [API] Provider use advanced search with quality filter (minimum score and classification)(xfsc-adv-search) · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-1329/L2-SIMPL-25100/README.md">SIMPL-25100</a> <b>L2</b> · A Consumer searches in the catalogues of a federated data space</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-1329/L2-SIMPL-25100/Epic-SIMPL-25071/README.md">SIMPL-25071</a> <b>Epic</b> · A Consumer selects federated catalogues for quick search via UI and API</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1329/L2-SIMPL-25100/Epic-SIMPL-25071/Story-SIMPL-31102/README.md">SIMPL-31102</a> <b>User story</b> · [UI] A Consumer selects federated catalogues for quick search via UI · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1329/L2-SIMPL-25100/Epic-SIMPL-25071/Story-SIMPL-33462/README.md">SIMPL-33462</a> <b>User story</b> · [API Implementation] extend API to request quick search from query-mapper of GA (xfsc-adv-search) · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1329/L2-SIMPL-25100/Epic-SIMPL-25071/Story-SIMPL-33471/README.md">SIMPL-33471</a> <b>User story</b> · [API Implementation] Federated Catalogues Retrieve API (xfsc-adv-search) · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1329/L2-SIMPL-25100/Epic-SIMPL-25071/Story-SIMPL-33996/README.md">SIMPL-33996</a> <b>User story</b> · [API Implementation] Federated Catalogues Retrieve API (query-mapper) · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1329/L2-SIMPL-25100/Epic-SIMPL-25071/Story-SIMPL-34213/README.md">SIMPL-34213</a> <b>User story</b> · [API Implementation] - extend API to request quick search from query-mapper of trusted GA (query mapper adapter) · <i>In development</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-1329/L2-SIMPL-25100/Epic-SIMPL-25074/README.md">SIMPL-25074</a> <b>Epic</b> · A Consumer selects federated catalogues for advanced search  via UI and API</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1329/L2-SIMPL-25100/Epic-SIMPL-25074/Story-SIMPL-31103/README.md">SIMPL-31103</a> <b>User story</b> · [UI] A Consumer selects federated catalogues for advanced search via UI · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1329/L2-SIMPL-25100/Epic-SIMPL-25074/Story-SIMPL-33465/README.md">SIMPL-33465</a> <b>User story</b> · [API Implementation] extend API to request advanced search from query-mapper of GA (xfsc-adv-search) · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1329/L2-SIMPL-25100/Epic-SIMPL-25074/Story-SIMPL-34211/README.md">SIMPL-34211</a> <b>User story</b> · [API Implementation] - extend API to request advanced search from query-mapper of GA (queryMapper Adapter) · <i>In development</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1329/L2-SIMPL-25100/Epic-SIMPL-25074/Story-SIMPL-35874/README.md">SIMPL-35874</a> <b>User story</b> · [UI] Advanced Search: Use SEARCH Schema for Federated Catalogue Queries · <i>In development</i></div>
</blockquote>
</details>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-4492/README.md">SIMPL-4492</a> <b>L1</b> · A Consumer consults the returned resources of a search request</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-4492/L2-SIMPL-4497/README.md">SIMPL-4497</a> <b>L2</b> · A Consumer consults the overview of resource descriptions returned from own catalogues by a search request</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-4492/L2-SIMPL-4497/Epic-SIMPL-25082/README.md">SIMPL-25082</a> <b>Epic</b> · A Consumer consults the overview of resource descriptions returned by a search request via UI and API</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-4492/L2-SIMPL-4497/Epic-SIMPL-25082/Story-SIMPL-250/README.md">SIMPL-250</a> <b>User story</b> · Show the search result in the UI - UI frontend for XFSC catalogue - Dialog search resource · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-4492/L2-SIMPL-4497/Epic-SIMPL-25082/Story-SIMPL-31141/README.md">SIMPL-31141</a> <b>User story</b> · [UI] A Consumer consults the overview of resource descriptions of my own catalogue returned by a search request via UI · <i>Planned</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-4492/L2-SIMPL-4497/Epic-SIMPL-25082/Story-SIMPL-31767/README.md">SIMPL-31767</a> <b>User story</b> · [BE] A Consumer consults the overview of resource descriptions returned by a search request via API · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-4492/L2-SIMPL-23885/README.md">SIMPL-23885</a> <b>L2</b> · A Consumer consults the details of a resource description returned from an own catalogue by a search request</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-4492/L2-SIMPL-23885/Epic-SIMPL-25083/README.md">SIMPL-25083</a> <b>Epic</b> · A Consumer consults the full contents of a resource description returned by a search request via UI and API</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-4492/L2-SIMPL-23885/Epic-SIMPL-25083/Story-SIMPL-2585/README.md">SIMPL-2585</a> <b>User story</b> · UI for displaying details in the Quick Search · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-4492/L2-SIMPL-23885/Epic-SIMPL-25083/Story-SIMPL-2589/README.md">SIMPL-2589</a> <b>User story</b> · UI for Search &quot;Details&quot; page · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-4492/L2-SIMPL-23885/Epic-SIMPL-25083/Story-SIMPL-24336/README.md">SIMPL-24336</a> <b>User story</b> · [API] API for retrieving a specific schema version (xfsc-adv-search) · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-4492/L2-SIMPL-23885/Epic-SIMPL-25083/Story-SIMPL-31769/README.md">SIMPL-31769</a> <b>User story</b> · [BE] A Consumer consults the full contents of a resource description returned by a search request via API · <i>Developed</i></div>
</blockquote>
</details>
<div>&emsp;&thinsp;<a href="L1-SIMPL-4492/L2-SIMPL-23885/Epic-SIMPL-25591/README.md">SIMPL-25591</a> <b>Epic</b> · A Consumer consults the policies of a resource description returned by a search request via UI</div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-4492/L2-SIMPL-27804/README.md">SIMPL-27804</a> <b>L2</b> · A Consumer consults the overview of resource descriptions returned by a search request from a federated catalogue</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-4492/L2-SIMPL-27804/Epic-SIMPL-29181/README.md">SIMPL-29181</a> <b>Epic</b> · A Consumer consults the overview of resource descriptions returned from federated catalogues by a search request via UI and API</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-4492/L2-SIMPL-27804/Epic-SIMPL-29181/Story-SIMPL-31142/README.md">SIMPL-31142</a> <b>User story</b> · [UI] A Consumer consults the overview of resource descriptions returned from federated catalogues by a search request via UI · <i>Planned</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-4492/L2-SIMPL-27804/Epic-SIMPL-29181/Story-SIMPL-31768/README.md">SIMPL-31768</a> <b>User story</b> · [BE] A Consumer consults the overview of resource descriptions returned from federated catalogues by a search request via API · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-4492/L2-SIMPL-27805/README.md">SIMPL-27805</a> <b>L2</b> · A Consumer consults the details of a resource description returned by a search request from a federated catalogue</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-4492/L2-SIMPL-27805/Epic-SIMPL-29182/README.md">SIMPL-29182</a> <b>Epic</b> · A Consumer consults the full contents of a resource description returned from a federated catalogue by a search request via UI and API</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-4492/L2-SIMPL-27805/Epic-SIMPL-29182/Story-SIMPL-31148/README.md">SIMPL-31148</a> <b>User story</b> · [UI] A Consumer consults the full contents of a resource description returned from a federated catalogue by a search request via UI · <i>Planned</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-4492/L2-SIMPL-27805/Epic-SIMPL-29182/Story-SIMPL-31770/README.md">SIMPL-31770</a> <b>User story</b> · [BE] A Consumer consults the full contents of a resource description returned from a federated catalogue by a search request via API · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-4492/L2-SIMPL-27805/Epic-SIMPL-29182/Story-SIMPL-33885/README.md">SIMPL-33885</a> <b>User story</b> · [API Implementation] API to get detail of federated resource description (xfsc-adv-search) · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-4492/L2-SIMPL-27806/README.md">SIMPL-27806</a> <b>L2</b> · A Trusted Governance Authority forwards a request for the details of a resource description to a Trustor Governance Authority</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-4492/L2-SIMPL-27806/Epic-SIMPL-29214/README.md">SIMPL-29214</a> <b>Epic</b> · A Governance Authority forwards a request for the details of a resource description to a Trustor Governance Authority via API</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-4492/L2-SIMPL-27806/Epic-SIMPL-29214/Story-SIMPL-31149/README.md">SIMPL-31149</a> <b>User story</b> · A Governance Authority forwards a request for the details of a resource description to a Trustor Governance Authority via API · <i>In development</i></div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-4492/L2-SIMPL-27807/README.md">SIMPL-27807</a> <b>L2</b> · A Governance Authority maps the identity attributes for a resource description request received from a Trusted Governance Authority</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-4492/L2-SIMPL-27807/Epic-SIMPL-29217/README.md">SIMPL-29217</a> <b>Epic</b> · A Governance Authority handles request for the details of a resource description from a Trusted Governance Authority via API</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-4492/L2-SIMPL-27807/Epic-SIMPL-29217/Story-SIMPL-31150/README.md">SIMPL-31150</a> <b>User story</b> · [API Implementation] A Governance Authority handles request for the details of a resource description from a Trusted Governance Authority via API · <i>In development</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-4492/L2-SIMPL-27807/Epic-SIMPL-30844/README.md">SIMPL-30844</a> <b>Epic</b> · A Governance Authority maps identity attributes from a request for the details of a resource description</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-4492/L2-SIMPL-27807/Epic-SIMPL-30844/Story-SIMPL-31151/README.md">SIMPL-31151</a> <b>User story</b> · A Governance Authority maps identity attributes from a request for the details of a resource description · <i>In development</i></div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-4492/L2-SIMPL-28871/README.md">SIMPL-28871</a> <b>L2</b> · A Governance Authority provides the details of a resource description to a Trusted Governance Authority</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-4492/L2-SIMPL-28871/Epic-SIMPL-29218/README.md">SIMPL-29218</a> <b>Epic</b> · A Governance Authority provides the details of resource description for a forwarded request to the Trusted Governance Authority requesting it</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-4492/L2-SIMPL-28871/Epic-SIMPL-29218/Story-SIMPL-31152/README.md">SIMPL-31152</a> <b>User story</b> · A Governance Authority provides the details of resource description for a forwarded request to the Trusted Governance Authority requesting it · <i>In development</i></div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-4492/L2-SIMPL-28872/README.md">SIMPL-28872</a> <b>L2</b> · A Governance Authority provides the details of a resource description from a federated catalogue</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-4492/L2-SIMPL-28872/Epic-SIMPL-29219/README.md">SIMPL-29219</a> <b>Epic</b> · A Governance Authority receives the details of a resource description from a Trustor Governance Authority via API</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-4492/L2-SIMPL-28872/Epic-SIMPL-29219/Story-SIMPL-31153/README.md">SIMPL-31153</a> <b>User story</b> · A Trusted Governance Authority forwards and receives resource-description details via API · <i>In development</i></div>
</blockquote>
</details>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-23878/README.md">SIMPL-23878</a> <b>L1</b> · A Governance Authority provides resource descriptions matching a search request from own catalogues</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-23878/L2-SIMPL-23882/README.md">SIMPL-23882</a> <b>L2</b> · The Governance Authority provides resource descriptions matching a search request from own catalogues</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-23878/L2-SIMPL-23882/Epic-SIMPL-25076/README.md">SIMPL-25076</a> <b>Epic</b> · The Governance Authority provides resource descriptions matching a quick search request from own catalogues</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-23878/L2-SIMPL-23882/Epic-SIMPL-25076/Story-SIMPL-178/README.md">SIMPL-178</a> <b>User story</b> · Make call to catalogue service to allow search of registered offering. · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-23878/L2-SIMPL-23882/Epic-SIMPL-25076/Story-SIMPL-329/README.md">SIMPL-329</a> <b>User story</b> · [API] API for the data catalogue · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-23878/L2-SIMPL-23882/Epic-SIMPL-25076/Story-SIMPL-431/README.md">SIMPL-431</a> <b>User story</b> · API for quick search into data catalogue · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-23878/L2-SIMPL-23882/Epic-SIMPL-25076/Story-SIMPL-1251/README.md">SIMPL-1251</a> <b>User story</b> · Enforce policy on search filtering · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-23878/L2-SIMPL-23882/Epic-SIMPL-25076/Story-SIMPL-31111/README.md">SIMPL-31111</a> <b>User story</b> · The Governance Authority filters resource descriptions matching a quick search request from own catalogues · <i>Developed</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-23878/L2-SIMPL-23882/Epic-SIMPL-25077/README.md">SIMPL-25077</a> <b>Epic</b> · The Governance Authority provides resource descriptions matching an advanced search request from own catalogues</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-23878/L2-SIMPL-23882/Epic-SIMPL-25077/Story-SIMPL-315/README.md">SIMPL-315</a> <b>User story</b> · Provide predefined Query for Search · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-23878/L2-SIMPL-23882/Epic-SIMPL-25077/Story-SIMPL-1250/README.md">SIMPL-1250</a> <b>User story</b> · API Advance Search · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-23878/L2-SIMPL-23882/Epic-SIMPL-25077/Story-SIMPL-31112/README.md">SIMPL-31112</a> <b>User story</b> · The Governance Authority filters resource descriptions matching an advanced search request from own catalogues · <i>Planned</i></div>
</blockquote>
</details>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-28853/README.md">SIMPL-28853</a> <b>L1</b> · A Trusted Governance Authority forwards a search request to a federated data space</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-28853/L2-SIMPL-27800/README.md">SIMPL-27800</a> <b>L2</b> · A Trusted Governance Authority forwards a search request to a Trustor Governance Authority</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-28853/L2-SIMPL-27800/Epic-SIMPL-29156/README.md">SIMPL-29156</a> <b>Epic</b> · A Trusted Governance Authority forwards federated search requests to Trustor Governance Authorities via API</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-28853/L2-SIMPL-27800/Epic-SIMPL-29156/Story-SIMPL-31113/README.md">SIMPL-31113</a> <b>User story</b> · A Trusted Governance Authority forwards federated search requests to Trustor Governance Authorities via API · <i>In development</i></div>
</blockquote>
</details>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-28854/README.md">SIMPL-28854</a> <b>L1</b> · A Trustor Governance Authority receives a search request from a trusted data space</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-28854/L2-SIMPL-28867/README.md">SIMPL-28867</a> <b>L2</b> · A Governance Authority maps the identity attributes for a search received from a Trusted Governance Authority</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-28854/L2-SIMPL-28867/Epic-SIMPL-29159/README.md">SIMPL-29159</a> <b>Epic</b> · A Governance Authority maps identity attributes from a federated search request</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-28854/L2-SIMPL-28867/Epic-SIMPL-29159/Story-SIMPL-31114/README.md">SIMPL-31114</a> <b>User story</b> · A Governance Authority maps identity attributes from a federated search request · <i>In development</i></div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-28854/L2-SIMPL-28868/README.md">SIMPL-28868</a> <b>L2</b> · A Governance Authority provides resource descriptions matching a search request received from a Trusted Governance Authority</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-28854/L2-SIMPL-28868/Epic-SIMPL-29080/README.md">SIMPL-29080</a> <b>Epic</b> · A Governance Authority provides resource descriptions matching an advanced search request from a Trusted Governance Authority</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-28854/L2-SIMPL-28868/Epic-SIMPL-29080/Story-SIMPL-31139/README.md">SIMPL-31139</a> <b>User story</b> · [API Implementation]A Governance Authority provides resource descriptions matching an advanced search request from a Trusted Governance Authority · <i>In development</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-28854/L2-SIMPL-28868/Epic-SIMPL-29086/README.md">SIMPL-29086</a> <b>Epic</b> · A Governance Authority provides resource descriptions matching a quick search request from a Trusted Governance Authority</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-28854/L2-SIMPL-28868/Epic-SIMPL-29086/Story-SIMPL-31138/README.md">SIMPL-31138</a> <b>User story</b> · [API-Implementation] A Governance Authority provides resource descriptions matching a quick search request from a Trusted Governance Authority · <i>In development</i></div>
</blockquote>
</details>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-28855/README.md">SIMPL-28855</a> <b>L1</b> · A Trustor Governance Authority provides the results for a search request to a trusted data space</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-28855/L2-SIMPL-25101/README.md">SIMPL-25101</a> <b>L2</b> · A Trustor Governance Authority provides resource descriptions matching a forwarded search request to a Trusted Governance Authority</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-28855/L2-SIMPL-25101/Epic-SIMPL-25079/README.md">SIMPL-25079</a> <b>Epic</b> · A Trustor Governance Authority provides resource descriptions matching a forwarded federated search request to a Trusted Governance Authority via API</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-28855/L2-SIMPL-25101/Epic-SIMPL-25079/Story-SIMPL-31106/README.md">SIMPL-31106</a> <b>User story</b> · A Trustor Governance Authority provides resource descriptions matching a forwarded federated search request to a Trusted Governance Authority via API · <i>In development</i></div>
</blockquote>
</details>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-28856/README.md">SIMPL-28856</a> <b>L1</b> · A Governance Authority provides resources</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-28856/L2-SIMPL-28870/README.md">SIMPL-28870</a> <b>L2</b> · A Governance Authority provides resources descriptions matching a search request to a Consumer</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-28856/L2-SIMPL-28870/Epic-SIMPL-29180/README.md">SIMPL-29180</a> <b>Epic</b> · A Governance Authority provides a consolidated search result to a Consumer</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-28856/L2-SIMPL-28870/Epic-SIMPL-29180/Story-SIMPL-31140/README.md">SIMPL-31140</a> <b>User story</b> · A Governance Authority provides a consolidated search result to a Consumer · <i>In development</i></div>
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
