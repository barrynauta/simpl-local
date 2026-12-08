> **Simpl-Open requirements.** [Requirements index](../README.md) · [PBI Browser](../pbi-browser.md#pbi-browser) · [Traceability Tree](../pbi-browser.md#traceability-tree)

<!--
key: SIMPL-10773
type: L0 Requirement
summary: "BP09B – Application Consumer consumes an application resource from Application Provider"
status: In Progress
priority: Low
impact_on: Business
published: "Yes"
requirement_type: [Functional]
requirement_version: "1.0"
children: [SIMPL-1368, SIMPL-25292, SIMPL-25298, SIMPL-25301, SIMPL-25303, SIMPL-25305]
created: 2025-02-26
updated: 2026-12-06
-->

# BP09B – Application Consumer consumes an application resource from Application Provider

> **Trace:** [Requirements](../README.md) › BP09B · SIMPL-10773 (L0)
>
> **L0 Requirement** · PUBLISHED IN WEB SITE: **Yes** · Requirement Type: **Functional** · Impact on: **Business**
>
> **See also:** [Business process description](business-process.md) · [Dynamic view](bp09b-dynamic-view.md)

<!-- field: description -->
## Description

Current: BP09B – Consumer receives a data processing service on a data resource via an application - SIMPL - Confluence

Under construction: BP09X – Consumer consumes an application resource from a Provider_NEW - SIMPL - Confluence

---

<!-- field: linked_page -->
## \[ARCHIVE\] BP09B – Consumer receives a data processing service on a data resource via an application_OLD

Status: IN REVIEW

- Summary of changes
- Overview
- Actors
- Assumptions
- Prerequisites
- Details

#### Summary of changes

| Change ID | Change | Impact | Status |
| --- | --- | --- | --- |
| C1 | Analysis Resource Address. Following step is added: BP09B.02 Provide data resource destination | Details&gt;Diagram&gt;step added Details&gt;BP09B.02&gt;step added | APPROVED |

#### Overview

![image-2025-7-11_15-15-47](media/BP09B__image-2025-7-11_15-15-47.png){width=750}

This business process covers the situation where a _Consumer_ has a usage contract for a certain data resource, and seeks to process that data resource via an application provided by a _Data Provide_r. This enables a _Consumer_ to access an application that offers restricted viewing (such as read only) or processing capabilities on the data resource in two possible scenarios:

**Scenario 1: A stand-alone application deployed on a dedicated infrastructure resource per Consumer**
In this scenario, the _Data Provider_ provisions dedicated infrastructure for each _Consumer_, hereby deploying an application that has access to the data source, and which can use its processing capabilities on the data source. The _Consumer_ only receives access to the application endpoints (e.g., web interface), allowing them to perform various processes on the data source, such as data analysis.

**Scenario 2: Shared access to an existing application**

In this scenario, deploying a dedicated application for each _Consumer_ is not feasible (e.g., due to expensive licensing) or not the preferred solution for the _Data Provider_. Instead, the _Consumer_ gains access to an existing application. The type of access depends on the _Application_ and the _Data Provider_ and is not controlled by Simpl-Open (it is beyond what is indicated in the contract). For instance, the application may have its own identity and access management system, allowing the creation of new user accounts for a _Consumer_ or the provision of temporary access.

It includes the following main steps:

- **Request data resource:** The _Consumer_ initiates the process by requesting a specific data resource from the _Data Provider_. This request is based on the information found in the data space catalogue, which was previously searched and identified by the Consumer.
- **Consumer consumes an infrastructure resource from a Provider:** In the case of a dedicated application (scenario 1), an infrastructure resource is provisioned in collaboration between the _Consumer_ and _Data Provider_ with the aim of deploying the application.
- **Deploy the application on the provisioned infrastructure:** In the case of a dedicated application (scenario 1), the _Data Provider_ deploys a dedicated application on the provisioned infrastructure resource. The deployment occurs automatically via the infrastructure provisioning mechanism, and the deployment script that is linked to the service offering / usage contract.
- **Provide access to the application:** The _Data Provider_ applies the access control rules and provides the _Consumer_ with the right access credentials.

#### Actors

The following actors are involved:

- _Consumer_
- _Data Provider_

#### Assumptions

No specific assumptions are made for this business process.

#### Prerequisites

The following prerequisites must be fulfilled:

- **Dataspace is configured:** The _Governance Authority_ has configured the data space catalogue with the corresponding vocabulary and schemas to have the general structure of a resource description, contract clauses, and other vital components (Business Process 2).
- **Consumer / Data Provider onboarded:** Both the _Consumer_ and _Data Provider_ must complete the onboarding process (Business Process 3A) before they can consume or provide any available resources.
- **End-User authenticated & authorised:** The _End-User_ is authenticated and has the appropriate role and permissions to perform the steps in the process (Business Process 3B).
- **Resource description is present in the data space catalogue:** A resource description must be published in the data space catalogue for the _Consumer_ to find a resource in the data space catalogue (Business Process 5). As such, it is assumed that the _Consumer_ has searched in the data space catalogue and found the resource description (Business Process 6).
- **Usage contract established for the data resource:** The _Consumer_ can consume the data resource according to the terms and conditions of the usage contract (Business Process 7).

#### Details

The following shows the detailed business process diagram and gives the step descriptions.

![image-2025-7-16_16-53-4](media/BP09B__image-2025-7-16_16-53-4.png)

**Trigger data resource consumption via an application**

The _Consumer_ initiates the process to consume a data resource via an application from a _Data Provider_.

**BP09B.01 Request data resource**

The _Consumer_ initiates the process by requesting a specific data resource from the _Data Provider_. This request is based on the resource description found in the data space catalogue, which was previously searched and identified by the _Consumer_.

**BP09B.02 Provide contact information for notifications**

The Consumer specifies the contact information (such as an email address) where notifications related to the provisioning process and the access information should be delivered.

**BP09B.03 Consumer consumes an infrastructure resource from a Provider (BP08)**

An infrastructure resource is provisioned in collaboration between the _Consumer_ and _Data Provider_ with the aim of deploying the application.

**BP09B.04 Deploy the application on the provisioned infrastructure resource**

The _Data Provider_ deploys a dedicated application on the provisioned infrastructure resource. The deployment occurs automatically via the infrastructure provisioning mechanism, and the deployment script that is linked to the service offering / usage contract.

**BP09B.05 Provide access to the application**

The _Data Provider_ configures and applies the access control rules, and provides the _Consumer_ with the right access credentials:

- Scenario 1: Access is granted automatically in the post configuration process, depending on the type and capabilities of the application.
- Scenario 2: Access is granted outside the scope of Simpl-Open, and may be done manually or automatically. Additionally, the provisioning or use of an infrastructure outside the boundary of the data space is probable, and is hence not be controlled by Simpl-Open.

**BP09B.06 Access the data resource via the application**

The _Consumer_ consumes the data resource via the application.

**Outcomes**

- **Data resource is processed using the data processing service:** The _Consumer_ accesses and consumes a data resource via an application provided by a _Data Provider_, following the establishment of appropriate agreements and access policies.

---

<!-- field: linked_page -->
## BP09B – Consumer consumes an application resource from a Provider

##### Summary of changes

| | | | |
| --- | --- | --- | --- |
| ID | Change | Roadmap item | Details |
| C1 | BP09B.02 Verify access policies: Update description 'consumption access policies' | R08 | Details&gt;Step description updated |

##### Overview

![HLv2](media/BP09B__HLv2.bmp){width=400}

This business process covers the situation where a _Application Consumer_ has a usage contract for a certain application resource, and seeks to access that application resource from the _Application Provider_ either within the same data space or from a federated data space. The aim of the process is to facilitate secure, transparent, and contractually governed access to an application resource within a data space, ensuring that both _Application Providers_ and _Application Consumers_ have clearly defined rights and obligations. The consumption of an application resource can be done through 4 possible scenarios:

- **Scenario 1: Code transfer** – The application code is directly transferred from the _Application Provider_ to the _Application Consumer_, who executes it on their own environment or simply uses it for other purposes (e.g. by integrating it into one of its components);

- **Scenario 2: Application bundled with the provisioning of infrastructure -** The application is made available to the Application _Consumer_ in a pre-packaged processing bundle that includes application and infrastructure, all pre-configured by the _Application Provider_. This corresponds to business process 8, where the post configuration of the infrastructure includes the deployment of the application resource;
- **Scenario 3: Deployment on infrastructure from an Infrastructure Provider or on local/cloud infrastructure** – The _Application Consumer_ deploys the application on an on-premises/cloud infrastructure or on an infrastructure previously acquired from an _Infrastructure Provider;_

- **Scenario 4: Access to Application-as-a-Service** – The _Application Consumer_ requests access to a managed service from the _Application Provider_ through the application catalogue.

The bundle scenario (scenario 2) and Application-as-a-Service scenario (scenario 4) make the application available in an environment controlled by the _Application Provider_, which allows them to control and monitor the usage of the application resource. For scenario 2 and scenario 3, the monitoring functionalities of Simpl-Open can be used. With code transfer (scenario 1) or the deployment of the application on local infrastructure, controlling or monitoring the usage of the application resource is not supported since the application resource is transferred to the _Application Consumer_. These scenarios are mostly appropriate for open-source applications, where the _Application Provider_ accepts that the _Application Consumer_ will run, modify, and control the application independently.

It includes the following main steps:

- **Request application resource**: The _Application Consumer_ initiates the process by requesting a specific application resource from the _Application Provider_. This request is based on the information previously identified by the _Application Consumer_ either in the local application catalogue or through federated cross-data-space catalogue search.
- **Provide access to the application resource**: The _Application Provider_ provides the _Consumer_ with the credentials and configurations to access and/or deploy the application.

##### Actors

The following actors are involved:

- _Application Provider_
- _Application Consumer_

##### Assumptions

The following assumptions are made for scenario 3:

- The _Application Consumer_ must have an application deployer component capable of reaching the target execution environment to perform the application deployment instructions, including in federated scenarios where the deployment instructions originate from a federated data space.

##### Prerequisites

The following prerequisites must be fulfilled for all scenarios:

- **Data space is configured:** The _Governance Authority_ has configured the catalogue with the corresponding vocabulary and schemas to have the general structure of a resource description, contract clauses, and other foundational components (Business Process 2);
- **Application Consumer / Application Provider onboarded:** Both the _Application Consumer_ and _Application Provider_ must complete the onboarding process (Business Process 3A) before they can consume or provide any available resources;
- **End User authenticated & authorised:** The _End User_ is authenticated and has the appropriate role and permissions to perform the steps in the process (Business Process 3B);
- **Resource description is present in the data space catalogue:** The application resource must be published in the application catalogue including its possible scenarios for application sharing with the _Application Consumer_ (Business Process 5B);
- **Resource is selected in the data space catalogue:** The application resource can be found by the _Application Consumer_ in the application catalogue (Business Process 6);
- **Usage contract established for the application resource**. A usage contract for the application resource must be in place to govern the terms of consumption (Business Process 7).
- **In the case of application resource consumption from a federated catalogue:**

    - Federation is configured: Federation relationships between the participating data spaces are established and configured through Tier 2 federation and identity attribute mapping (Business Process 2D).

    - Federated catalogue search is configured: Federated cross-data-space catalogue search is configured between directly federated data spaces (Business Process 6 / R25).

    - Resource description is present in a federated data space catalogue: The application resource description is published in a federated data space catalogue and is discoverable according to the configured federation relationships and access policies.

    - Usage contract is established across federated data spaces: The Application Consumer and Application Provider have established a valid usage contract for the application resource through BP07.

Additionally, following prerequisites must be fulfilled for scenario 2:

- **Resource description is present in the data space catalogue:** The publication of the application resource includes a reference to the deployment script and post provisioning with the deployment of the application and the infrastructure (Business Process 5B).

Additionally, following prerequisites must be fulfilled for scenario 3:

- **Resource description is present in the data space catalogue:** The publication of the application resource must include following information (Business Process 5B):

    - The requirements for the runtime environment needed to use the application;
    - The application deployment instructions.

There are no additional prerequisites for scenario 1 and 4.

##### Details

The following shows the detailed business process diagram and gives the step descriptions.

![BP09B - Detailed View - Consumer consumes an application resource from a Provider](media/BP09B__Detailed-View-Consumer-consumes-an-application-resource-from-a-Provider.bmp){width=732}

**Trigger application resource consumption**

The _Application Consumer_ initiates the process to consume an application resource from an _Application Provider,_ either within the same data space or from a federated data space.

**BP09B.01 Request an application resource**

The _Application Consumer_ selects an application either from the local application catalogue or from a federated data space catalogue. Depending on the scenario for application sharing, following actions are taken by the _Application Consumer_:

- **Scenario 1:** Specify the contact information for providing credentials/connection details so that the application code can be accessed by the _Application Consumer_;

- **Scenario 2:** Specify the contact information (such as an email address) where notifications related to the provisioning process and the application access information should be delivered;
- **Scenario 3:** Specify the destination (endpoints and access credentials) so that the application deployment instructions can be made available to the _Application Consumer_;
- **Scenario 4:** Specify the contact information for providing credentials/connection details so that the managed service can be accessed by the _Application Consumer._

**BP09B.02 Verify access policies**

The _Application Provider_ verifies whether the _Consumer_ complies with the consumption access policies. The _Consumer_ is notified of non-compliance with access policies.

**Scenario 1 & 4: Access to application code or managed service**

Details

**BP09B.03 Provide access to the application resource**

The _Application Provider_ provides access to the application code or managed service by providing the required credentials and connection details to the _Application Consumer_ (e.g., for application code: git access token or similar credentials, for hosted services: service URL, API key, or equivalent information), regardless of whether the Application Consumer belongs to the same data space or to a federated data space.

**Scenario 2: Application bundled with the provisioning of infrastructure**

Details

**BP09B.04 Provision the infrastructure resource bundled with the application resource (BP08)**

The _Application Provider_ provisions the infrastructure and then deploys the application on that provisioned infrastructure. The deployment occurs automatically via the infrastructure provisioning mechanism, and the deployment script that is linked to the resource description:

- The _Application Provider_ provisions the infrastructure resource (BP08.03);
- The _Application Provider_ performs the post configuration process, which includes the deployment of the application resource (BP08.04);
- The _Application Provider_ provides access to the infrastructure resource by providing the required credentials and connection details to the _Application Consumer_ (BP08.05).

**Scenario 3: Deployment on infrastructure from an Infrastructure Provider or local infrastructure**

Details

**BP09B.05 Prepare and provide the application deployment instructions**

The Application Provider prepares and configures the application deployment instructions by:

- Providing the selected set of application deployment instructions to the _Application Consumer_.

As a result, the application deployment instructions are made available in a preconfigured way to the _Application Consumer_. Some of the configured variables are placeholder variables that need to be completed by the _Application Consumer_ (Step BP09B.06). This ensures that they retain full control over sensitive information.

**BP09B.06 Finalise the preparation of the application deployment instructions**

The _Application Consumer_ finalises the preparation of the application deployment instructions by:

- Setting the placeholder variables that were not provided in step BP09B.04;
- Injecting sensitive credentials (e.g., database passwords, API tokens);
- Customising runtime parameters.

**BP09B.07 Perform the steps from the application deployment instructions**

The _Application Consumer_ performs the steps from the application deployment instructions so that the application resource can be consumed on their target runtime environment.

**BP09B.08 Access the application resource**

The _Application Consumer_ consumes the application resource via the channel indicated on the resource description, either within the same data space or across federated data spaces according to the configured federation relationships.

**Outcomes**

- **Application resource is consumed:** The _Application Consumer_ accesses and consumes an application resource provided by the Application Provider, either within the same data space or across federated data spaces according to the configured federation relationships, following the policies from the established usage contract.

---

<!-- field: relations -->
## Relations

**Children**

- 🔗 [SIMPL-1368 - A Provider verifies the consumption access policies of an application resource consumption request](L1-SIMPL-1368/README.md) (L1 Requirement)
- 🔗 [SIMPL-25292 - A Consumer requests an application resource](L1-SIMPL-25292/README.md) (L1 Requirement)
- 🔗 [SIMPL-25298 - A Provider provides access to the application resource](L1-SIMPL-25298/README.md) (L1 Requirement)
- 🔗 [SIMPL-25301 - A Provider provides the application deployment instructions](L1-SIMPL-25301/README.md) (L1 Requirement)
- 🔗 [SIMPL-25303 - A Consumer finalises the preparation of the application deployment instructions](L1-SIMPL-25303/README.md) (L1 Requirement)
- 🔗 [SIMPL-25305 - A Consumer performs the steps from the application deployment instructions](L1-SIMPL-25305/README.md) (L1 Requirement)

## What this folder holds

This page is the L0 item SIMPL-10773, which stands for the business process. Under it are 6 high-level requirements (L1), each with its detailed requirements (L2), the Epics that deliver them and the user stories that build them. In total **40 items:** 1 L0, 6 L1, 10 L2, 14 Epic, 9 User story.

| L1 | High-level requirement | Items under it |
| --- | --- | --- |
| [SIMPL-1368](L1-SIMPL-1368/README.md) | A Provider verifies the consumption access policies of an application resource consumption request | 3 |
| [SIMPL-25292](L1-SIMPL-25292/README.md) | A Consumer requests an application resource | 7 |
| [SIMPL-25298](L1-SIMPL-25298/README.md) | A Provider provides access to the application resource | 8 |
| [SIMPL-25301](L1-SIMPL-25301/README.md) | A Provider provides the application deployment instructions | 3 |
| [SIMPL-25303](L1-SIMPL-25303/README.md) | A Consumer finalises the preparation of the application deployment instructions | 3 |
| [SIMPL-25305](L1-SIMPL-25305/README.md) | A Consumer performs the steps from the application deployment instructions | 9 |

## Tree

Every item, with its level and title. Expand an item to see what is under it. User stories also show how far their development is: Planned, In development or Developed.

<details open>
<summary><a href="README.md">SIMPL-10773</a> <b>L0</b> · BP09B – Application Consumer consumes an application resource from Application Provider</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-1368/README.md">SIMPL-1368</a> <b>L1</b> · A Provider verifies the consumption access policies of an application resource consumption request</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-1368/L2-SIMPL-6109/README.md">SIMPL-6109</a> <b>L2</b> · A Provider verifies the consumption access policies of an application resource consumption request</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-1368/L2-SIMPL-6109/Epic-SIMPL-6110/README.md">SIMPL-6110</a> <b>Epic</b> · A Provider verifies the consumption access policies of an application resource consumption request</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1368/L2-SIMPL-6109/Epic-SIMPL-6110/Story-SIMPL-6111/README.md">SIMPL-6111</a> <b>User story</b> · Enforce Access policy · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-25292/README.md">SIMPL-25292</a> <b>L1</b> · A Consumer requests an application resource</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-25292/L2-SIMPL-25293/README.md">SIMPL-25293</a> <b>L2</b> · A Consumer manages credentials lifecycle for deployment delivery</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-25292/L2-SIMPL-25293/Epic-SIMPL-24796/README.md">SIMPL-24796</a> <b>Epic</b> · A Consumer manages credentials lifecycle for deployment delivery</div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-25292/L2-SIMPL-25296/README.md">SIMPL-25296</a> <b>L2</b> · A Consumer submits a request for application consumption</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-25292/L2-SIMPL-25296/Epic-SIMPL-24225/README.md">SIMPL-24225</a> <b>Epic</b> · A consumer submits an application consumption request</div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-25292/L2-SIMPL-25297/README.md">SIMPL-25297</a> <b>L2</b> · A Provider receives a notification of an application consumption request</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-25292/L2-SIMPL-25297/Epic-SIMPL-24227/README.md">SIMPL-24227</a> <b>Epic</b> · A Provider receives a consumption request</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-25292/L2-SIMPL-25297/Epic-SIMPL-24227/Story-SIMPL-26061/README.md">SIMPL-26061</a> <b>User story</b> · Provider Notification for Application Consumption · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-25298/README.md">SIMPL-25298</a> <b>L1</b> · A Provider provides access to the application resource</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-25298/L2-SIMPL-25299/README.md">SIMPL-25299</a> <b>L2</b> · A Provider provides access to the application code</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-25298/L2-SIMPL-25299/Epic-SIMPL-24228/README.md">SIMPL-24228</a> <b>Epic</b> · A Provider provides access to the application code</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-25298/L2-SIMPL-25299/Epic-SIMPL-24228/Story-SIMPL-28543/README.md">SIMPL-28543</a> <b>User story</b> · Trigger Dagster workflow for application code access credentials delivery · <i>Developed</i></div>
</blockquote>
</details>
<div>&emsp;&thinsp;<a href="L1-SIMPL-25298/L2-SIMPL-25299/Epic-SIMPL-27360/README.md">SIMPL-27360</a> <b>Epic</b> · A Provider provides access to the application code [Extension federation]</div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-25298/L2-SIMPL-25299/Epic-SIMPL-36982/README.md">SIMPL-36982</a> <b>Epic</b> · A Provider provides access to the application code [Improvement]</div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-25298/L2-SIMPL-25300/README.md">SIMPL-25300</a> <b>L2</b> · A Provider provides access to a managed service</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-25298/L2-SIMPL-25300/Epic-SIMPL-24229/README.md">SIMPL-24229</a> <b>Epic</b> · A Provider provides access to the managed application service</div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-25298/L2-SIMPL-25300/Epic-SIMPL-27361/README.md">SIMPL-27361</a> <b>Epic</b> · A Provider provides access to the managed application service [Extension federation]</div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-25301/README.md">SIMPL-25301</a> <b>L1</b> · A Provider provides the application deployment instructions</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-25301/L2-SIMPL-25302/README.md">SIMPL-25302</a> <b>L2</b> · A Provider makes the deployment instructions available to a Consumer</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-25301/L2-SIMPL-25302/Epic-SIMPL-24230/README.md">SIMPL-24230</a> <b>Epic</b> · A Provider makes the deployment instructions available to the Consumer</div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-25301/L2-SIMPL-25302/Epic-SIMPL-28193/README.md">SIMPL-28193</a> <b>Epic</b> · A Consumer deploys the application [Extension federation]</div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-25303/README.md">SIMPL-25303</a> <b>L1</b> · A Consumer finalises the preparation of the application deployment instructions</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-25303/L2-SIMPL-25304/README.md">SIMPL-25304</a> <b>L2</b> · A Consumer integrates parameters and secrets in the application deployment instructions</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-25303/L2-SIMPL-25304/Epic-SIMPL-24070/README.md">SIMPL-24070</a> <b>Epic</b> · A consumer finalise the application deployment configuration</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-25303/L2-SIMPL-25304/Epic-SIMPL-24070/Story-SIMPL-26919/README.md">SIMPL-26919</a> <b>User story</b> · [Backend][Update] Receiving email with SSH Key documentation · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-25305/README.md">SIMPL-25305</a> <b>L1</b> · A Consumer performs the steps from the application deployment instructions</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-25305/L2-SIMPL-25306/README.md">SIMPL-25306</a> <b>L2</b> · A Consumer initiates the automated deployment execution</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-25305/L2-SIMPL-25306/Epic-SIMPL-24071/README.md">SIMPL-24071</a> <b>Epic</b> · A Consumer deploys the application</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-25305/L2-SIMPL-25306/Epic-SIMPL-24071/Story-SIMPL-26451/README.md">SIMPL-26451</a> <b>User story</b> · [UI][Integration] UI–Backend Integration for Deployment Script “Type” Attribute · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-25305/L2-SIMPL-25306/Epic-SIMPL-24071/Story-SIMPL-27845/README.md">SIMPL-27845</a> <b>User story</b> · Consumer triggers application deployment in a designated runtime environment via SemaphoreUI · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-25305/L2-SIMPL-25306/Epic-SIMPL-24071/Story-SIMPL-28667/README.md">SIMPL-28667</a> <b>User story</b> · [Backend][Implementation] Deployment Script Types Management · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-25305/L2-SIMPL-25306/Epic-SIMPL-24071/Story-SIMPL-29370/README.md">SIMPL-29370</a> <b>User story</b> · [UI][integration] UI-Backend Integration for Deployment Script Type Management · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-25305/L2-SIMPL-25307/README.md">SIMPL-25307</a> <b>L2</b> · A Consumer monitors deployment progress and validates results</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-25305/L2-SIMPL-25307/Epic-SIMPL-24133/README.md">SIMPL-24133</a> <b>Epic</b> · A Consumer monitors the deployment process of an application</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-25305/L2-SIMPL-25307/Epic-SIMPL-24133/Story-SIMPL-27854/README.md">SIMPL-27854</a> <b>User story</b> · Consumer monitors application deployment logs and status through SemaphoreUI · <i>Developed</i></div>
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
