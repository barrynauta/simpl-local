> **Simpl-Open requirements.** [Requirements index](../README.md) · [PBI Browser](../pbi-browser.md#pbi-browser) · [Traceability Tree](../pbi-browser.md#traceability-tree)

<!--
key: SIMPL-10772
type: L0 Requirement
summary: "BP09A – Consumer consumes a data resource from a Provider"
status: In Progress
priority: Low
impact_on: Business
published: "Yes"
requirement_type: [Functional]
requirement_version: "1.0"
children: [SIMPL-1371, SIMPL-5395, SIMPL-29381, SIMPL-30001]
created: 2025-02-26
updated: 2026-12-06
-->

# BP09A – Consumer consumes a data resource from a Provider

> **Trace:** [Requirements](../README.md) › BP09A · SIMPL-10772 (L0)
>
> **L0 Requirement** · PUBLISHED IN WEB SITE: **Yes** · Requirement Type: **Functional** · Impact on: **Business**
>
> **See also:** [Business process description](business-process.md) · [Dynamic view](bp09a-dynamic-view.md)

<!-- field: description -->
## Description

Current: BP09A – Consumer consumes a data resource from a Provider - SIMPL - Confluence

Under construction: BP09A – Consumer consumes a data resource from a Provider_NEW - SIMPL - Confluence

---

<!-- field: linked_page -->
## \[ARCHIVE\] BP09A – Consumer consumes a data resource from a Provider_OLD

Status: IN REVIEW

#### Summary of changes Overview Actors Assumptions Prerequisites Details

#### Summary of changes

| Change ID | Change | Impact | Status |
| --- | --- | --- | --- |
| C1 | Analysis Resource Address. Following step is added: BP09A.02 Provide data resource destination | Details&gt;Diagram&gt;step added Details&gt;BP09A.02&gt;step added | APPROVED |

#### Overview

![BP09A - High level view](media/BP09A__High-level-view.jpg){width=580}

This business process covers the situation where a _Consumer_ has a usage contract for a certain data resource, and seeks to access that data resource from a _Data Provider_. The aim of the process is to facilitate secure, transparent, and contractually governed access to a data resource within a data space, ensuring that both _Data Providers_ and _Consumers_ have clearly defined rights and obligations. It involves the most basic and traditional type of access to a data resource: _Data Providers_ are able to grant _Consumers_ access to a data resource. The _Data Provider_ can provide access to the data resource using various methods (e.g., direct download link, file transfer via various existing technologies, etc.).

It includes the following main step:

- **Request data resource:** The _Consumer_ initiates the process by requesting a specific data resource from the _Data Provider_. This request is based on the resource description previously identified by the _Consumer_ in the data space catalogue.
- **Provide access to the data resource:** The _Data Provider_ applies the access control rules and provides the _Consumer_ with the right access credentials.

#### Actors

The following actors are involved:

- _Data Provider_
- _Consumer_

#### Assumptions

No specific assumptions are made for this business process.

#### Prerequisites

The following prerequisites must be fulfilled:

- **Data space is configured:** The _Governance Authority_ has configured the catalogue with the corresponding vocabulary and schemas to have the general structure of a resource description, contract clauses, and other foundational components (Business Process 2).
- **Consumer / Data Provider onboarded:** Both the _Consumer_ and _Data Provider_ must complete the onboarding process (Business Process 3A) before they can consume or provide any available resources.
- **End-User authenticated & authorised:** The _End-User_ is authenticated and has the appropriate role and permissions to perform the steps in the process (Business Process 3B).
- **Resource description is present in the data space catalogue:** A resource description must be published in the data space catalogue for the _Consumer_ to find a resource in the data space catalogue (Business Process 5). As such, it is assumed that the _Consumer_ has searched in the data space catalogue and found the resource description (Business Process 6).
- **Usage contract established for the data resource:** The _Consumer_ can consume the data resource according to the terms and conditions of the usage contract (Business Process 7).

#### Details

The following shows the detailed business process diagram and gives the step descriptions.

![image-2025-7-11_13-34-12](media/BP09A__image-2025-7-11_13-34-12.png)

**Trigger data resource consumption**

The _Consumer_ initiates the process to consume a data resource from a _Data Provider_.

**BP09A.01 Request data resource**

The _Consumer_ initiates the process by requesting a specific data resource from the _Data Provider_. This request is based on the information found in the data space catalogue, which was previously searched and identified by the _Consumer_.

**BP09A.02 Provide data resource destination**

The _Consumer_ specifies the data resource destination or location where the requested data resource should be delivered or made accessible. This may include providing a URL, a cloud storage location, or a system endpoint depending on the agreed data transfer method. The address must comply with the _Provider_'s technical and security requirements to ensure successful and secure data delivery.

**BP09A.03 Provide access to the data resource**

The _Data Provider_ provides the data resource via various means (e.g., direct download link, file transfer via various existing technologies, etc.), as indicated on the resource description published in the data space catalogue for this data resource and the usage contract, and accordingly the data resource can be accessed or downloaded.

**BP09A.04 Access the data resource**

The _Consumer_ consumes the data resource via the channel indicated on the resource description.

**Outcomes**

- **Data resource is consumed:** The _Consumer_ accesses and consumes a data resource provided by a _Data Provider_, following the establishment of appropriate agreements and access policies.

---

<!-- field: linked_page -->
## BP09A – Consumer consumes a data resource from a Provider

##### Summary of changes

| | | | |
| --- | --- | --- | --- |
| ID | Change | Roadmap item | Details |
| C1 | BP09A.03 | R20 | Details&gt;Step addedDetails&gt;All subsequent steps renumbered |

##### Overview

![BP09A High Level - Consumer consumes a data resource from a Provider](media/BP09A__High-Level-Consumer-consumes-a-data-resource-from-a-Provider.bmp){width=543}

This business process covers the situation where a _Data Consumer_ has a usage contract for a certain data resource, and seeks to access that data resource from the _Data Provider_ either within the same data space or from a federated data space. The aim of the process is to facilitate secure, transparent, and contractually governed access to a data resource within a data space, ensuring that both _Data Providers_ and _Data Consumers_ have clearly defined rights and obligations. The consumption of a data resource can be done through 4 possible scenarios, based on the requirements for infrastructure, processing logic, or control of the runtime environments depending on the _Provider’s_ preferences:

- **Scenario 1: Direct transfer** – The data resource is made available to the _Data Consumer_ through a direct transfer from the _Data Provider_.
- **Scenario 2: Data bundled with an application and the provisioning of infrastructure** – The data resource is made available to the _Data Consumer_ in a pre-packaged processing bundle that includes data, application, and infrastructure, all pre-configured by the _Data Provider_. This corresponds to business process 8, where the post configuration of the infrastructure includes the deployment of the data and application resource.
- **Scenario 3: Data bundled with deployment of an application** – The data resource is made available to the _Data Consumer_ in a pre-packaged bundle that includes data and application, pre-configured by the _Data Provider_. The _Data Consumer_ is expected to provision the target runtime environment on infrastructure from an _Infrastructure Provider_ or on local infrastructure. This corresponds to business process 9B (scenario 3), where the application deployment instructions include the loading of the data resource.

- **Scenario 4: Access to Data-as-a-Service** – The _Data Consumer_ requests access to a managed service from the Data Provider through the data catalogue. This corresponds to business process 9B (scenario 4), where the managed service includes the data resource.

The bundle scenarios (scenario 2 & 3) and the DaaS scenario (scenario 4) make the data available in a managed service or application, which allows the _Data Provider_ to control and monitor the usage of the data resource. For scenario 2 and scenario 3 (if the application is deployed on infrastructure from an _Infrastructure Provider_), the monitoring functionalities of Simpl-Open can be used. With direct transfer (scenario 1), controlling or monitoring the usage of the data resource is not supported since the data resource is transferred to the _Data Consumer_.

It includes the following main steps:

- **Request data resource:** The _Data Consumer_ initiates the process by requesting a specific data resource from the _Data Provider_. This request is based on the resource description previously identified by the _Data Consumer_ either in the same data space catalogue or through federated cross-data-space catalogue search.
- **Provide access to the data resource:** The _Data Provider_ provides access to the _Data Consumer according_ to the selected consumption scenario.

##### Actors

The following actors are involved:

- _Data Provider_
- _Data Consumer_

Note: Depending on the chosen scenario, the _Data Provider_ also plays a role as _Application and/or Infrastructure Provider_.

##### Assumptions

The following assumptions are made for scenario 3:

- The _Data Consumer_ must have an application deployer component capable of reaching the target execution environment to perform the application deployment instructions, including in federated scenarios where the application deployment instructions originate from a federated data space.

##### Prerequisites

The following prerequisites must be fulfilled for all scenarios:

- **Data space is configured:** The _Governance Authority_ has configured the data catalogue with the corresponding vocabulary and schemas to have the general structure of a resource description, contract clauses, and other foundational components (Business Process 2).
- **Data Consumer / Data Provider onboarded:** Both the _Data Consumer_ and _Data Provider_ must complete the onboarding process (Business Process 3A) before they can consume or provide any available resources.
- **User authenticated & authorised:** The _End User_ is authenticated and has the appropriate role and permissions to perform the steps in the process (Business Process 3B).
- **Resource description is present in the data space catalogue:** The data resource must be published in the data catalogue including its possible scenarios for data sharing with the Data _Consumer_ (Business Process 5B);
- **Resource is selected in the data space catalogue:** The data resource can be found by the _Data Consumer_ either in the local data catalogue or through federated cross-data-space catalogue search (Business Process 6 / R25);
- **Usage contract established for the data resource**. A usage contract for the data resource must be in place to govern the terms of consumption (Business Process 7).
- **In the case of data resource consumption from a federated catalogue:**

    - Federation is configured: Federation relationships between the participating data spaces are established and configured through Tier 2 federation and identity attribute mapping (Business Process 2D).

    - Federated catalogue search is configured: Federated cross-data-space catalogue search is configured between directly federated data spaces (Business Process 6 / R25).

    - Resource description is present in a federated data space catalogue: The data resource description is published in a federated data space catalogue and is discoverable according to the configured federation relationships and access policies.

    - Usage contract is established across federated data spaces: The Data Consumer and Data Provider have established a valid usage contract for the data resource through BP07.

Additionally, following prerequisites must be fulfilled for scenario 1:

- **Resource description is present in the data space catalogue:** The publication of the data resource must include resource address source for data sharing (Business Process 5B).

Additionally, following prerequisites must be fulfilled for scenario 2:

- **Resource description is present in the data space catalogue:** The publication of the data resource includes a reference to the deployment script and post provisioning with the deployment of the application and loading of the data resource (Business Process 5B).

Additionally, following prerequisites must be fulfilled for scenario 3:

- **Resource description is present in the data space catalogue:** The publication of the data resource must include following information (Business Process 5B):

    - The requirements for the runtime environment needed to use the application (that exposes the data resource);
    - The application deployment instructions including the reference to the data resource.

There are no additional prerequisites for scenario 4.

##### Details

The following shows the detailed business process diagram and gives the step descriptions.

![BP09A Detailed Level - Consumer consumes a data resource from a Provider](media/BP09A__Detailed-Level-Consumer-consumes-a-data-resource-from-a-Provider.bmp){width=632}

**Trigger data resource consumption**

The _Data Consumer_ initiates the process to consume a data resource from a _Data Provider_ either within the same data space or from a federated data space.

**BP09A.01 Request a data resource**

The _Data Consumer_ initiates the process by requesting a specific data resource from the _Data Provider_. This request is based on the information found in the data space catalogue or through federated cross-data-space catalogue, which was previously searched and identified by the _Data Consumer_. The remainder of the data consumption process depends on the data sharing method, which is published in the data catalogue with the resource description.

The Data _Consumer_ selects a data resource from the local data catalogue or from a federated data space catalogue. Depending on the scenario for data sharing, following actions are taken by the _Data Consumer_:

- **Scenario 1:** Specify the data resource destination or location where the requested data resource should be delivered. This may include providing a URL, a cloud storage location, or a system endpoint, depending on the agreed data transfer method;

- **Scenario 2:** Specify the contact information (such as an email address) where notifications related to the provisioning process and the application access information should be delivered;
- **Scenario 3:** Specify the destination (endpoints and access credentials) so that the application deployment instructions can be made available to the _Data Consumer_;
- **Scenario 4:** Specify the contact information for providing credentials/connection details so that the managed service can be accessed by the _Data Consumer._

**BP09A.02 Verify access policies**

The _Data Provider_ verifies whether the _Data Consumer_ complies with the consumption access policies. The _Data Consumer_ is notified of non-compliance with access policies.

**BP09A.03 Verify resource and contract consent status**

The _Data Provider_ verifies whether the resource and contract consent status are active. The _Data Consumer_ is notified if the consent status is withdrawn.

**Scenario 1: Direct transfer**

Details

**BP09A.04 Transfer the data resource**

The _Data Provider_ transfers the data resource via various means (e.g., direct download link, file transfer via various existing technologies, etc.) to the _Data Consumer_, with the method published in the data space catalogue for this data resource regardless of whether the _Data Consumer_ belongs to the same data space or to a federated data space.

**Scenario 2: Data bundled with provisioning of infrastructure**

Details

**BP09A.05 Provision the infrastructure resource bundled with the application and data resource (BP08)**

The _Data Provider_ deploys a dedicated application with the data resource on the provisioned infrastructure resource. The deployment occurs automatically via the infrastructure provisioning mechanism, and the deployment script that is linked to the resource description:

- The _Data Provider_ provisions the infrastructure resource (BP08.03);
- The _Data Provider_ performs the post configuration process, which includes the deployment of the application and data resource (BP08.04);
- The _Data Provider_ provides access to the infrastructure resource by providing the required credentials and connection details to the _Data Consumer_ (BP08.05).

**Scenario 3: Data bundled with deployment of an application**

Details

**BP09A.06 Provide access to the application resource bundled with the data resource (BP09B scenario 3)**

The _Data Provider_ and Data Consumer collaborate to prepare and perform the application deployment instructions bundled with the data resource on a runtime environment hosted on infrastructure from an _Infrastructure Provider_ or on local infrastructure. This thus corresponds to business process 9B (scenario 3), where the application deployment instructions include the loading of the data resource:

- The _Provider_ prepares and provides the application deployment instructions (BP09B.05);
- The _Consumer_ finalises the preparation of the application deployment instructions (BP09B.06);
- The _Consumer_ performs the steps from the application deployment instructions (BP09B.07).

**Scenario 4: Access to Data-as-a-Service**

Details

**BP09A.07 Provide access to the managed service bundled with the data resource (BP09B scenario 4)**

The _Data Provider_ provides access to the managed service by providing the required credentials and connection details to the _Data Consumer_ (e.g.,service URL, API key, or equivalent information). This corresponds to business process 9B (scenario 4), where the managed service includes the data resource.

**BP09A.08 Access the data resource**

The _Data Consumer_ consumes the data resource via the channel indicated on the resource description either within the same data space or across federated data spaces according to the configured federation relationships.

**Outcomes**

- **Data resource is consumed:** The _Data Consumer_ accesses and consumes a data resource provided by a _Data Provider_ either within the same data space or across federated data spaces according to the configured federation relationships, following the establishment of appropriate agreements and access policies.

---

<!-- field: relations -->
## Relations

**Children**

- 🔗 [SIMPL-1371 - A Provider transfers a data resource to a Consumer](L1-SIMPL-1371/README.md) (L1 Requirement)
- 🔗 [SIMPL-5395 - A Consumer requests a data resource](L1-SIMPL-5395/README.md) (L1 Requirement)
- 🔗 [SIMPL-29381 - A Provider verifies the consumption access policies of a data resource consumption request](L1-SIMPL-29381/README.md) (L1 Requirement)
- 🔗 [SIMPL-30001 - A Provider verifies the consent status during a data resource consumption request](L1-SIMPL-30001/README.md) (L1 Requirement)

## What this folder holds

This page is the L0 item SIMPL-10772, which stands for the business process. Under it are 4 high-level requirements (L1), each with its detailed requirements (L2), the Epics that deliver them and the user stories that build them. In total **40 items:** 1 L0, 4 L1, 6 L2, 12 Epic, 17 User story.

| L1 | High-level requirement | Items under it |
| --- | --- | --- |
| [SIMPL-1371](L1-SIMPL-1371/README.md) | A Provider transfers a data resource to a Consumer | 15 |
| [SIMPL-5395](L1-SIMPL-5395/README.md) | A Consumer requests a data resource | 13 |
| [SIMPL-29381](L1-SIMPL-29381/README.md) | A Provider verifies the consumption access policies of a data resource consumption request | 2 |
| [SIMPL-30001](L1-SIMPL-30001/README.md) | A Provider verifies the consent status during a data resource consumption request | 5 |

## Tree

Every item, with its level and title. Expand an item to see what is under it. User stories also show how far their development is: Planned, In development or Developed.

<details open>
<summary><a href="README.md">SIMPL-10772</a> <b>L0</b> · BP09A – Consumer consumes a data resource from a Provider</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-1371/README.md">SIMPL-1371</a> <b>L1</b> · A Provider transfers a data resource to a Consumer</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-1371/L2-SIMPL-1784/README.md">SIMPL-1784</a> <b>L2</b> · A Provider transfers a data resource to a Consumer</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-1371/L2-SIMPL-1784/Epic-SIMPL-2501/README.md">SIMPL-2501</a> <b>Epic</b> · API synchronous data transfer</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1371/L2-SIMPL-1784/Epic-SIMPL-2501/Story-SIMPL-6113/README.md">SIMPL-6113</a> <b>User story</b> · Synchronous data transfer from S3 Storage · <i>Developed</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-1371/L2-SIMPL-1784/Epic-SIMPL-17703/README.md">SIMPL-17703</a> <b>Epic</b> · Provider transfers a large data resource to a Consumer using bulk transfer</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1371/L2-SIMPL-1784/Epic-SIMPL-17703/Story-SIMPL-18816/README.md">SIMPL-18816</a> <b>User story</b> · A Provider transfers a data resource to a Consumer via S3 Bulk data transfer · <i>Developed</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-1371/L2-SIMPL-1784/Epic-SIMPL-18361/README.md">SIMPL-18361</a> <b>Epic</b> · A Provider transfers a data resource to a Consumer via eDelivery</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1371/L2-SIMPL-1784/Epic-SIMPL-18361/Story-SIMPL-18355/README.md">SIMPL-18355</a> <b>User story</b> · Trigger data transfer using eDelivery as a resource sharing method · <i>Developed</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-1371/L2-SIMPL-1784/Epic-SIMPL-20233/README.md">SIMPL-20233</a> <b>Epic</b> · A Provider streams a data resource to a Consumer</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1371/L2-SIMPL-1784/Epic-SIMPL-20233/Story-SIMPL-23001/README.md">SIMPL-23001</a> <b>User story</b> · A Provider streams a data resource to a Consumer · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1371/L2-SIMPL-1784/Epic-SIMPL-20233/Story-SIMPL-30824/README.md">SIMPL-30824</a> <b>User story</b> · [API] Retrieve Kafka broker information for Data Streaming (contract-consumption-be) · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1371/L2-SIMPL-1784/Epic-SIMPL-20233/Story-SIMPL-30825/README.md">SIMPL-30825</a> <b>User story</b> · [API] Retrieve Kafka broker information for Data Streaming (edc-connector-adapter-be) · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1371/L2-SIMPL-1784/Epic-SIMPL-20233/Story-SIMPL-30827/README.md">SIMPL-30827</a> <b>User story</b> · [UI] Implement Kafka Transfer Information Visualization for Data Streaming Assets · <i>Developed</i></div>
</blockquote>
</details>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1371/L2-SIMPL-1784/Epic-SIMPL-28723/README.md">SIMPL-28723</a> <b>Epic</b> · A Provider transfers a data resource to a Consumer [Extension federation]</div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-1371/L2-SIMPL-30017/README.md">SIMPL-30017</a> <b>L2</b> · A Provider sets up a VPN tunnel to transfer a data resource to a Consumer</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1371/L2-SIMPL-30017/Epic-SIMPL-30018/README.md">SIMPL-30018</a> <b>Epic</b> · A Provider sets up a VPN tunnel to transfer a data resource to a Consumer based on the predefined VPN configuration</div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-5395/README.md">SIMPL-5395</a> <b>L1</b> · A Consumer requests a data resource</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-5395/L2-SIMPL-5396/README.md">SIMPL-5396</a> <b>L2</b> · A Consumer submits a request for data consumption</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-5395/L2-SIMPL-5396/Epic-SIMPL-5634/README.md">SIMPL-5634</a> <b>Epic</b> · A consumer submits a data consumption request via UI and API</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-5395/L2-SIMPL-5396/Epic-SIMPL-5634/Story-SIMPL-6778/README.md">SIMPL-6778</a> <b>User story</b> · UI for requesting a resource via the search client · <i>Developed</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-5395/L2-SIMPL-5396/Epic-SIMPL-6118/README.md">SIMPL-6118</a> <b>Epic</b> · Request a bundle for built-in visualization application</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-5395/L2-SIMPL-5396/Epic-SIMPL-6118/Story-SIMPL-5310/README.md">SIMPL-5310</a> <b>User story</b> · [Spike] Deploy Apache Superset · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-5395/L2-SIMPL-5396/Epic-SIMPL-6118/Story-SIMPL-6120/README.md">SIMPL-6120</a> <b>User story</b> · Requesting a bundled infra plus service through API (for data visualization) · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-5395/L2-SIMPL-5396/Epic-SIMPL-6118/Story-SIMPL-7619/README.md">SIMPL-7619</a> <b>User story</b> · Request a bundle resource using the infra extension · <i>Developed</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-5395/L2-SIMPL-5396/Epic-SIMPL-8341/README.md">SIMPL-8341</a> <b>Epic</b> · A Consumer defines the resource destination address for resource sharing</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-5395/L2-SIMPL-5396/Epic-SIMPL-8341/Story-SIMPL-10304/README.md">SIMPL-10304</a> <b>User story</b> · [API] Extend the Contract Consumption API for Retrieving Available Resource Destination Templates (Consumer) · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-5395/L2-SIMPL-5396/Epic-SIMPL-8341/Story-SIMPL-10305/README.md">SIMPL-10305</a> <b>User story</b> · [UI] Viewing the Resource Destination Templates (Consumer) · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-5395/L2-SIMPL-5396/Epic-SIMPL-8341/Story-SIMPL-12637/README.md">SIMPL-12637</a> <b>User story</b> · [API] Resource Destination Address Validation Based on Resource Sharing Method and Consumer Template · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-5395/L2-SIMPL-5396/Epic-SIMPL-8341/Story-SIMPL-13541/README.md">SIMPL-13541</a> <b>User story</b> · [UI] Filling in and Submitting the Resource Destination Template (Consumer) · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-5395/L2-SIMPL-5396/Epic-SIMPL-8341/Story-SIMPL-13636/README.md">SIMPL-13636</a> <b>User story</b> · [API] Resource Destination Address Validation Upon Consumer Resource Transfer · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-29381/README.md">SIMPL-29381</a> <b>L1</b> · A Provider verifies the consumption access policies of a data resource consumption request</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-29381/L2-SIMPL-29382/README.md">SIMPL-29382</a> <b>L2</b> · A Provider verifies the consumption access policies of a data resource consumption request</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-29381/L2-SIMPL-29382/Epic-SIMPL-29383/README.md">SIMPL-29383</a> <b>Epic</b> · A Provider verifies the consumption access policies of a data resource consumption request</div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-30001/README.md">SIMPL-30001</a> <b>L1</b> · A Provider verifies the consent status during a data resource consumption request</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-30001/L2-SIMPL-30002/README.md">SIMPL-30002</a> <b>L2</b> · A Provider verifies the resource consent status during a data consumption request</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-30001/L2-SIMPL-30002/Epic-SIMPL-30003/README.md">SIMPL-30003</a> <b>Epic</b> · A Provider verifies the resource consent status of the resource from the data consumption request</div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-30001/L2-SIMPL-30004/README.md">SIMPL-30004</a> <b>L2</b> · A Provider verifies the contract consent status during a data consumption request</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-30001/L2-SIMPL-30004/Epic-SIMPL-30005/README.md">SIMPL-30005</a> <b>Epic</b> · A Provider verifies the contract consent status of the usage contract from the data consumption request</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-30001/L2-SIMPL-30004/Epic-SIMPL-30005/Story-SIMPL-35926/README.md">SIMPL-35926</a> <b>User story</b> · Retrieve usage contract and associated contract consent assertion link · <i>Planned</i></div>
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
