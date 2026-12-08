> **Simpl-Open requirements.** [Requirements index](../README.md) · [PBI Browser](../pbi-browser.md#pbi-browser) · [Traceability Tree](../pbi-browser.md#traceability-tree)

<!--
key: SIMPL-10771
type: L0 Requirement
summary: "BP08 – Consumer consumes an infrastructure resource from a Provider"
status: In Progress
priority: Low
impact_on: Business
published: "Yes"
requirement_type: [Functional]
requirement_version: "1.0"
children: [SIMPL-1375, SIMPL-1380, SIMPL-1384, SIMPL-1385, SIMPL-1387, SIMPL-1388, SIMPL-6098, SIMPL-27052, SIMPL-29095, SIMPL-30251, SIMPL-30273]
created: 2025-02-26
updated: 2026-12-06
-->

# BP08 – Consumer consumes an infrastructure resource from a Provider

> **Trace:** [Requirements](../README.md) › BP08 · SIMPL-10771 (L0)
>
> **L0 Requirement** · PUBLISHED IN WEB SITE: **Yes** · Requirement Type: **Functional** · Impact on: **Business**
>
> **See also:** [Business process description](business-process.md) · [Dynamic view](bp08-dynamic-view.md)

<!-- field: description -->
## Description

Link BP08: BP08 – Consumer consumes an infrastructure resource from a Provider - SIMPL - Confluence

---

<!-- field: linked_page -->
## BP08 – Consumer consumes an infrastructure resource from a Provider

##### Summary of changes

| Change ID | Change | Roadmap item | Impact | Status |
| --- | --- | --- | --- | --- |
| C1 | Analysis R08 Policy management. Following step is added: BP08.03 Verify access policies | R08 HLF3 | Details&gt;Diagram&gt;step added Details&gt;BP08.03&gt;step added | APPROVED |
| C2 | Federation aspects | R59 | Overview Assumptions Prerequisites Details&gt;Trigger Details&gt;Outcome | APPROVED |
| C3 | Policies in schema BP08.03 Verify access policies | R08 | Details&gt;BP08.03&gt;step description updated | APPROVED |
| C4 | Following steps are added: BP08.09 Provide the edge resource deployment instructions BP08.10 Perform the steps from the edge resource deployment instructions | R29 | Details&gt;Diagram&gt;step added Details&gt;BP08.09, BP08.10&gt;steps added | IN REVIEW |
| C5 | Following outcome is added: BP08 Edge resource deployed on the edge environment | R29 | Details&gt;Diagram&gt;outcome added Details&gt;BP08&gt;outcome added | IN REVIEW |
| C6 | Providing and performing updates to provisioned infrastructure resources BP08.11 and 12 added | BP08 refinement | Details&gt;Diagram&gt;steps added Details&gt;BP08&gt;outcome added | IN REVIEW |

##### Overview

![PCBP08HLv2](media/BP08__PCBP08HLv2.bmp){width=532}

This business process covers the situation where a _Consumer_ has a usage contract for a certain infrastructure resource, and seeks to consume that infrastructure resource from an _Infrastructure Provider_ within the same data space or from a federated data space _._ The aim of the process is to facilitate secure, transparent, and contractually governed access to an infrastructure resource within a data space, ensuring that both the _Infrastructure Provider_ and _Consumer_ have clearly defined rights and obligations. The _Consumer_ can consume the infrastructure resource until it is decommissioned.

It includes the following main steps:

- **Request infrastructure resource:** The _Consumer_ requests the infrastructure resource from the _Infrastructure Provider_ either within the same data space or from a federated data space.
- **Provision infrastructure resource:** The _Infrastructure Provider_ provisions and configures the infrastructure resource on a dedicated environment specific for the _Consumer_.
- **Provide access to infrastructure resource:** The _Infrastructure Provider_ applies the access control rules and provides the _Consumer_ with the right access credentials.

##### Actors

The following actors are involved in the business process:

- _Infrastructure Provider_
- _Consumer_

##### Assumptions

The following assumptions are made:

- The _Infrastructure Provider_ has its services available and running.
- The _Consumer_ understands the available infrastructure resources from the _Infrastructure Provider_ (within the same data space or from a federated data space) and knows how to use them.

##### Prerequisites

The following prerequisites must be fulfilled:

- **Data space is configured:** The _Governance Authority_ has configured the catalogue with the corresponding vocabulary and schemas to have the general structure of a resource description, contract clauses, and other vital components (Business Process 2).
- **Consumer / Infrastructure Provider onboarded:** Both the _Consumer_ and _Infrastructure Provider_ must complete the onboarding process (Business Process 3A) before they can consume or provide any available resources.
- **End-User authenticated & authorised:** The _End-User_ is authenticated and has the appropriate role and permissions to perform the steps in the process (Business Process 3B).
- **Resource description is present in the data space catalogue:** A resource description must be published in the data space catalogue for the _Consumer_ to find a resource in the data space catalogue (Business Process 5). As such, it is assumed that the _Consumer_ has searched in the data space catalogue and found the resource description (Business Process 6).
- In the case of infrastructure resource consumption from a federated catalogue:

    - Federation is configured: Federation relationships between the participating data spaces are established and configured through Tier 2 federation and identity attribute mapping (Business Process 2D).

    - Federated catalogue search is configured: Federated cross-data-space catalogue search is configured between federated data spaces (Business Process 6 / R25).

    - Resource description is present in a federated data space catalogue: The infrastructure resource description is published in a federated data space catalogue and is discoverable according to the configured federation relationships and access policies.

    - Usage contract is established across federated data spaces: The Consumer and Infrastructure Provider have established a valid usage contract for the infrastructure resource through BP07.

##### Details

The following shows the detailed business process diagram and gives the step descriptions.

Current diagram

![BP08 - Detailed View - Consumer consumes an infrastructure resource from a Provider](media/BP08__Detailed-View-Consumer-consumes-an-infrastructure-resource-from-a-Provider.bmp){width=842}

New proposed diagram

![Untitled Diagram-1789540730774](media/BP08__Untitled-Diagram-1789540730774.png){width=600}

**Trigger infrastructure resource consumption**

The _Consumer_ initiates the process to consume an infrastructure resource from an _Infrastructure Provider_ either within the same data space or from a federated data space.

**BP08.01 Request infrastructure resource**

 The _Consumer_ requests the infrastructure resource from the _Infrastructure Provider_ either within the same data space or from a federated data space:

- Initial consumption request to provision the infrastructure resource and provide access, or;
- Renewal request for an infrastructure consumption that was previously provisioned, but for which the access needs to be renewed (e.g. in case of expiration of access credentials).

**BP08.02 Provide contact information for notifications**

The Consumer specifies the contact information (such as an email address) where notifications related to the provisioning process and the access information should be delivered.

**BP08.03 Verify access policies**

The _Infrastructure Provider_ verifies whether the _Consumer_ complies with the consumption access policies. The _Consumer_ is informed of non-compliance with access policies.

In case of an initial consumption request, this triggers the provisioning of the infrastructure resource. In case of a renewal request, access to the infrastructure resource is renewed and provided to the Consumer.

**BP08.04 Provision infrastructure resource**

 The _Infrastructure Provider_ provisions and configures the infrastructure resource for a dedicated environment specific for the _Consumer_.

**BP08.05 Post configuration**

If the deployment script contains any part for the post configuration process, such as deployment of applications or loading datasets or images, the _Infrastructure Provider_ performs the necessary actions in the post configuration phase.

**BP08.06 Provide access to the infrastructure resource**

 The _Infrastructure Provider_ configures and applies usage and access policies (e.g., who has access, the instance usage duration, resource limitations) on the infrastructure resource (and the applications/datasets, if they are a part of the deployment script) based on the usage contract, and provides the _Consumer_ with the right access credentials regardless of whether the Consumer belongs to the same data space or to a federated data space.

The Infrastructure Provider provides access to the infrastructure resource for the Consumer, and sends an output message with instructions to access the resource (e.g. link to secure location to fetch access credentials, connection details) to the Consumer.

For cloud & edge resources, the output message contains instructions for accessing the cloud resource and deploying the edge resource.

**BP08.07 Access the infrastructure resource**

The _Consumer_ consumes the infrastructure resource either within the same data space or across federated data spaces according to the configured federation relationships until the resource is decommissioned.

**BP08.08 Remediate errors and notify Consumer**

If during the provisioning or post configuration process an error occurs, both the _Consumer_ and the _Infrastructure Provider_ are be informed through a notification. The _Infrastructure Provider_ subsequently reviews the process to solve the errors and manually continue and monitor the process until the errors are remediated, until the infrastructure resource can be made available as per the usage contract. The Infrastructure Provider informs the _Consumer_ of the outcome of the remediation process.

**BP08.09 Provide the edge resource deployment instructions**

For cloud & edge bundles, the Infrastructure Provider generates and provides the edge resource deployment instructions to the _Consumer_. These include the connection to the cloud resource and the synchronisation mechanism between the edge and cloud resource.

**BP08.10 Perform the steps from the edge resource deployment instructions**

The _Consumer_ performs the steps from the edge resource deployment instructions so that the edge resource can be consumed on the edge environment:

- The Consumer integrates the edge environment details (endpoints and access credentials) in the edge resource deployment instructions;
- The edge resource is deployed on the edge environment using the deployment instructions, including the setup of the the synchronisation mechanism between the edge and cloud resource.

**BP08.11 Provide instructions to update provisioned infrastructure resource**

The Infrastructure Provider prepares instructions for updating a provisioned infrastructure resource with new features or patches. The Infrastructure Provider sends an output message to the Consumers of the provisioned infrastructure resources.

**BP08.12 Update provisioned infrastructure resource**

The Consumer updates the provisioned infrastructure resource based on the instructions received from the Infrastructure Provider.

**Outcome**

- **Infrastructure resource is consumed:** The Consumer can consume the infrastructure resource either within the same data space or across federated data spaces according to the configured federation relationships, based on the usage contract details, including the access policies and decommissioning terms and conditions (e.g., decommissioning of the resource at the end of the contract).
- **Edge resource deployed on the edge environment:** If the infrastructure resource is a cloud & edge bundle, the Consumer can consume the edge resource of the cloud & edge bundle, and the data processed at the edge will be synchronised to the linked cloud resource as specified in the resource description;
- **Provisioned infrastructure resource is updated**: The Consumer has performed the updates such as new features or patches on the infrastructure resource based on the instructions received from the Infrastructure Provider.

---

<!-- field: relations -->
## Relations

**Children**

- 🔗 [SIMPL-1375 - Mechanisms to configure and provision VMs](L1-SIMPL-1375/README.md) (L1 Requirement)
- 🔗 [SIMPL-1380 - Catalogue of services](L1-SIMPL-1380/README.md) (L1 Requirement)
- 🔗 [SIMPL-1384 - Orchestration across multiple cloud and edge service providers](L1-SIMPL-1384/README.md) (L1 Requirement)
- 🔗 [SIMPL-1385 - Mechanisms to configure and provision infrastructure resources](L1-SIMPL-1385/README.md) (L1 Requirement)
- 🔗 [SIMPL-1387 - Using infrastructure from a provider - Credential Management](L1-SIMPL-1387/README.md) (L1 Requirement)
- 🔗 [SIMPL-1388 - A Consumer accesses an infrastructure resource](L1-SIMPL-1388/README.md) (L1 Requirement)
- 🔗 [SIMPL-6098 - A Consumer requests an infrastructure resource](L1-SIMPL-6098/README.md) (L1 Requirement)
- 🔗 [SIMPL-27052 - A Provider provides access to the infrastructure resource](L1-SIMPL-27052/README.md) (L1 Requirement)
- 🔗 [SIMPL-29095 - A Provider verifies the access policies of an infrastructure resource consumption request](L1-SIMPL-29095/README.md) (L1 Requirement)
- 🔗 [SIMPL-30251 - A Consumer performs the steps from the edge resource deployment instructions](L1-SIMPL-30251/README.md) (L1 Requirement)
- 🔗 [SIMPL-30273 - An Infrastructure Provider provides the edge resource deployment instructions](L1-SIMPL-30273/README.md) (L1 Requirement)

## What this folder holds

This page is the L0 item SIMPL-10771, which stands for the business process. Under it are 11 high-level requirements (L1), each with its detailed requirements (L2), the Epics that deliver them and the user stories that build them. In total **54 items:** 1 L0, 11 L1, 14 L2, 17 Epic, 11 User story.

| L1 | High-level requirement | Items under it |
| --- | --- | --- |
| [SIMPL-1375](L1-SIMPL-1375/README.md) | Mechanisms to configure and provision VMs | 0 |
| [SIMPL-1380](L1-SIMPL-1380/README.md) | Catalogue of services | 1 |
| [SIMPL-1384](L1-SIMPL-1384/README.md) | Orchestration across multiple cloud and edge service providers | 8 |
| [SIMPL-1385](L1-SIMPL-1385/README.md) | Mechanisms to configure and provision infrastructure resources | 2 |
| [SIMPL-1387](L1-SIMPL-1387/README.md) | Using infrastructure from a provider - Credential Management | 0 |
| [SIMPL-1388](L1-SIMPL-1388/README.md) | A Consumer accesses an infrastructure resource | 0 |
| [SIMPL-6098](L1-SIMPL-6098/README.md) | A Consumer requests an infrastructure resource | 4 |
| [SIMPL-27052](L1-SIMPL-27052/README.md) | A Provider provides access to the infrastructure resource | 17 |
| [SIMPL-29095](L1-SIMPL-29095/README.md) | A Provider verifies the access policies of an infrastructure resource consumption request | 2 |
| [SIMPL-30251](L1-SIMPL-30251/README.md) | A Consumer performs the steps from the edge resource deployment instructions | 6 |
| [SIMPL-30273](L1-SIMPL-30273/README.md) | An Infrastructure Provider provides the edge resource deployment instructions | 2 |

## Tree

Every item, with its level and title. Expand an item to see what is under it. User stories also show how far their development is: Planned, In development or Developed.

<details open>
<summary><a href="README.md">SIMPL-10771</a> <b>L0</b> · BP08 – Consumer consumes an infrastructure resource from a Provider</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1375/README.md">SIMPL-1375</a> <b>L1</b> · Mechanisms to configure and provision VMs</div>
<details>
<summary><a href="L1-SIMPL-1380/README.md">SIMPL-1380</a> <b>L1</b> · Catalogue of services</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1380/L2-SIMPL-1739/README.md">SIMPL-1739</a> <b>L2</b> · Triggering Mechanism</div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-1384/README.md">SIMPL-1384</a> <b>L1</b> · Orchestration across multiple cloud and edge service providers</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1384/L2-SIMPL-1629/README.md">SIMPL-1629</a> <b>L2</b> · Unified Orchestration Mechanism</div>
<details>
<summary><a href="L1-SIMPL-1384/L2-SIMPL-1630/README.md">SIMPL-1630</a> <b>L2</b> · Cross-Platform Service Management</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1384/L2-SIMPL-1630/Epic-SIMPL-2111/README.md">SIMPL-2111</a> <b>Epic</b> · Infrastructure Provider provides instructions to the Consumer for updating provisioned infrastructure resources</div>
<details>
<summary><a href="L1-SIMPL-1384/L2-SIMPL-1630/Epic-SIMPL-2112/README.md">SIMPL-2112</a> <b>Epic</b> · Allow Service Decommissioning</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1384/L2-SIMPL-1630/Epic-SIMPL-2112/Story-SIMPL-10013/README.md">SIMPL-10013</a> <b>User story</b> · Manual decommissioning to rely on resource ID · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1384/L2-SIMPL-1630/Epic-SIMPL-2112/Story-SIMPL-10714/README.md">SIMPL-10714</a> <b>User story</b> · Decommissioning based on a unique identifier · <i>Developed</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-1384/L2-SIMPL-1630/Epic-SIMPL-31860/README.md">SIMPL-31860</a> <b>Epic</b> · A Provider performs the decommissioning actions for infrastructure resources that are decommissioned manually</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1384/L2-SIMPL-1630/Epic-SIMPL-31860/Story-SIMPL-34627/README.md">SIMPL-34627</a> <b>User story</b> · [UI][Integration]Provider performs Manual Decommissioning for Manually Provisioned Resources · <i>In development</i></div>
</blockquote>
</details>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-1385/README.md">SIMPL-1385</a> <b>L1</b> · Mechanisms to configure and provision infrastructure resources</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1385/L2-SIMPL-1788/README.md">SIMPL-1788</a> <b>L2</b> · Template and Policy Engine for VM</div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1385/L2-SIMPL-1789/README.md">SIMPL-1789</a> <b>L2</b> · Integration with Cloud APIs through Crossplane</div>
</blockquote>
</details>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1387/README.md">SIMPL-1387</a> <b>L1</b> · Using infrastructure from a provider - Credential Management</div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1388/README.md">SIMPL-1388</a> <b>L1</b> · A Consumer accesses an infrastructure resource</div>
<details>
<summary><a href="L1-SIMPL-6098/README.md">SIMPL-6098</a> <b>L1</b> · A Consumer requests an infrastructure resource</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-6098/L2-SIMPL-6100/README.md">SIMPL-6100</a> <b>L2</b> · A Consumer submits a request for infrastructure consumption</div>
<details>
<summary><a href="L1-SIMPL-6098/L2-SIMPL-27242/README.md">SIMPL-27242</a> <b>L2</b> · A Consumer submits a renewal request for infrastructure consumption</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-6098/L2-SIMPL-27242/Epic-SIMPL-27244/README.md">SIMPL-27244</a> <b>Epic</b> · A Consumer submits a renewal request for infrastructure consumption</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-6098/L2-SIMPL-27242/Epic-SIMPL-27244/Story-SIMPL-36133/README.md">SIMPL-36133</a> <b>User story</b> · [UI][integration][Credencial portal] Consumer sends a renewal Credentials request for a given infrastructure resource via Consumer Agent Credentials portal · <i>Planned</i></div>
</blockquote>
</details>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-27052/README.md">SIMPL-27052</a> <b>L1</b> · A Provider provides access to the infrastructure resource</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-27052/L2-SIMPL-27053/README.md">SIMPL-27053</a> <b>L2</b> · A Provider creates and sends an output message with renewal of access details to the Consumer</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-27052/L2-SIMPL-27053/Epic-SIMPL-27113/README.md">SIMPL-27113</a> <b>Epic</b> · A Provider generates and sends an output message with renewal of access details to the Consumer</div>
<details>
<summary><a href="L1-SIMPL-27052/L2-SIMPL-27053/Epic-SIMPL-27114/README.md">SIMPL-27114</a> <b>Epic</b> · A Provider creates and sends an output message with renewal of access details to the Consumer</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-27052/L2-SIMPL-27053/Epic-SIMPL-27114/Story-SIMPL-31479/README.md">SIMPL-31479</a> <b>User story</b> · [UI][integration]Provider manually renews credential on Provisioned Resources and send an email output template with a credential link · <i>Planned</i></div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-27052/L2-SIMPL-27268/README.md">SIMPL-27268</a> <b>L2</b> · A Provider creates and sends an output message with access details to the Consumer</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-27052/L2-SIMPL-27268/Epic-SIMPL-27246/README.md">SIMPL-27246</a> <b>Epic</b> · A Provider generates and sends an output message with access details to the Consumer for a pre-provisioned infrastructure resource</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-27052/L2-SIMPL-27268/Epic-SIMPL-27246/Story-SIMPL-33434/README.md">SIMPL-33434</a> <b>User story</b> · Triggering DBaaS provisioning with notification · <i>Planned</i></div>
</blockquote>
</details>
<div>&emsp;&thinsp;<a href="L1-SIMPL-27052/L2-SIMPL-27268/Epic-SIMPL-27250/README.md">SIMPL-27250</a> <b>Epic</b> · A Provider creates and sends an output message with access details to the Consumer for a pre-provisioned infrastructure resource</div>
<details>
<summary><a href="L1-SIMPL-27052/L2-SIMPL-27268/Epic-SIMPL-27269/README.md">SIMPL-27269</a> <b>Epic</b> · A Provider creates and sends an output message with access details to the Consumer</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-27052/L2-SIMPL-27268/Epic-SIMPL-27269/Story-SIMPL-31477/README.md">SIMPL-31477</a> <b>User story</b> · [UI][integration]Provider manually inputs credential on Provisioned Resources to generate and send an email output template with a credential link · <i>In development</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-27052/L2-SIMPL-27268/Epic-SIMPL-27271/README.md">SIMPL-27271</a> <b>Epic</b> · A Provider generates and sends an output message with access details to the Consumer</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-27052/L2-SIMPL-27268/Epic-SIMPL-27271/Story-SIMPL-13211/README.md">SIMPL-13211</a> <b>User story</b> · Restructuring of e-mail template for provisioning status' due to post-configuration information split · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-27052/L2-SIMPL-27268/Epic-SIMPL-27271/Story-SIMPL-31383/README.md">SIMPL-31383</a> <b>User story</b> · Email notification is sent with secure credential access URL upon VM provisioning completion · <i>Planned</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-27052/L2-SIMPL-27268/Epic-SIMPL-27271/Story-SIMPL-33431/README.md">SIMPL-33431</a> <b>User story</b> · Triggering K8S cluster provisioning with notification · <i>Planned</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-27052/L2-SIMPL-27268/Epic-SIMPL-27271/Story-SIMPL-34626/README.md">SIMPL-34626</a> <b>User story</b> · [Credencial Link] Consumer receives provisioning notification email and retrieves credentials via secure single-resource portal link · <i>Planned</i></div>
</blockquote>
</details>
<div>&emsp;&thinsp;<a href="L1-SIMPL-27052/L2-SIMPL-27268/Epic-SIMPL-28190/README.md">SIMPL-28190</a> <b>Epic</b> · A Provider provides access to an infrastructure resource [Extension federation]</div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-27052/L2-SIMPL-27268/Epic-SIMPL-30247/README.md">SIMPL-30247</a> <b>Epic</b> · A Provider generates and sends an output message with access details to the Consumer [Cloud &amp; Edge Extension]</div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-29095/README.md">SIMPL-29095</a> <b>L1</b> · A Provider verifies the access policies of an infrastructure resource consumption request</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-29095/L2-SIMPL-29096/README.md">SIMPL-29096</a> <b>L2</b> · A Provider verifies the access policies of an infrastructure resource consumption request</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-29095/L2-SIMPL-29096/Epic-SIMPL-29097/README.md">SIMPL-29097</a> <b>Epic</b> · A Provider verifies the access policies of an infrastructure resource consumption request</div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-30251/README.md">SIMPL-30251</a> <b>L1</b> · A Consumer performs the steps from the edge resource deployment instructions</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-30251/L2-SIMPL-30252/README.md">SIMPL-30252</a> <b>L2</b> · A Consumer integrates the edge environment details in the edge resource deployment instructions</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-30251/L2-SIMPL-30252/Epic-SIMPL-30254/README.md">SIMPL-30254</a> <b>Epic</b> · A Consumer integrates the edge environment details in the edge resource deployment instructions received from the Infrastructure Provider</div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-30251/L2-SIMPL-30267/README.md">SIMPL-30267</a> <b>L2</b> · A Consumer initiates the deployment execution of the edge resource</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-30251/L2-SIMPL-30267/Epic-SIMPL-30268/README.md">SIMPL-30268</a> <b>Epic</b> · A Consumer initiates the deployment execution of the edge resource after integrating the edge environment details</div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-30251/L2-SIMPL-30271/README.md">SIMPL-30271</a> <b>L2</b> · A Consumer monitors deployment progress and validates results</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-30251/L2-SIMPL-30271/Epic-SIMPL-30272/README.md">SIMPL-30272</a> <b>Epic</b> · A Consumer monitors deployment progress of the edge resource and validates results</div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-30273/README.md">SIMPL-30273</a> <b>L1</b> · An Infrastructure Provider provides the edge resource deployment instructions</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-30273/L2-SIMPL-30249/README.md">SIMPL-30249</a> <b>L2</b> · An Infrastructure Provider provides the edge resource deployment instructions</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-30273/L2-SIMPL-30249/Epic-SIMPL-30250/README.md">SIMPL-30250</a> <b>Epic</b> · An Infrastructure Provider provides the edge resource deployment instructions to the Consumer</div>
</blockquote>
</details>
</blockquote>
</details>
</blockquote>
</details>

---

_Generated by `tools/build-requirements/build.py` from the foundations repositories `requirements` and `business-processes`. Manual changes here will be overwritten._
