> **Simpl-Open requirements.** [Requirements index](../README.md) · [PBI Browser](../pbi-browser.md#pbi-browser) · [Traceability Tree](../pbi-browser.md#traceability-tree)

<!--
key: SIMPL-10770
type: L0 Requirement
summary: "BP07 – Consumer and Provider establish a usage contract for selected catalogue items"
status: In Progress
priority: Low
impact_on: Business
published: "Yes"
requirement_type: [Functional]
requirement_version: "1.0"
children: [SIMPL-16690, SIMPL-16694, SIMPL-16697, SIMPL-16702, SIMPL-16705, SIMPL-16707, SIMPL-16718, SIMPL-16721]
created: 2025-02-26
updated: 2026-12-06
-->

# BP07 – Consumer and Provider establish a usage contract for selected catalogue items

> **Trace:** [Requirements](../README.md) › BP07 · SIMPL-10770 (L0)
>
> **L0 Requirement** · PUBLISHED IN WEB SITE: **Yes** · Requirement Type: **Functional** · Impact on: **Business**
>
> **See also:** [Business process description](business-process.md) · [Dynamic view](bp07-dynamic-view.md)

<!-- field: description -->
## Description

Link BP07: BP07 – Consumer and Provider establish a usage contract for selected catalogue items - SIMPL - Confluence

---

<!-- field: linked_page -->
## BP07 – Consumer and Provider establish a usage contract for selected catalogue items

##### Summary of changes

| | | | |
| --- | --- | --- | --- |
| ID | Change | Roadmap item | Details |
| C1 | BP07.02 Verify access policies | R08 | Details&gt;Step description updated |
| C2 | BP07.04 | R50 | Details&gt;Step description updated |
| C3 | BP07.03 | R20 | Overview&gt;Step added Details&gt;Step added Details&gt;All subsequent steps renumbered |
| C4 | BP07.04 | Correction | Details&gt;Diagram&gt;Step description updated |
| C5 | BP07.04 | Correction | Details&gt;Step description updated |
| C6 | Details Overview | Correction Correction | Details&gt;Diagram&gt;Blocks' title update Details&gt;Diagram&gt;Steps numbering update |

##### Overview

![BP07 - High View - Consumer and Provider establish a Usage Contract for selected Catalogue items (copy)](media/BP07__High-View-Consumer-and-Provider-establish-a-Usage-Contract-for-selected-Catalogue-items-copy.bmp){width=432}

This business process covers the situation where a _Consumer_ seeks to access a data, application, or infrastructure resource from a _Provider_ either within the same data space or from a federated data space. To gain access, both parties must establish a usage contract. This legally binding contract defines the rights, limits, and obligations of both parties, including pricing, usage limits, data retention policies, and service level agreements (SLAs). The _Consumer_ also agrees to the licensing terms set by the _Provider_.

Usage contracts are established in two scenarios:

1. New resource consumption: Whenever a _Consumer_ wants to access a new resource from a _Provider_.
1. Usage contract expiration: As usage contracts are immutable, a new usage contract must be created when an existing one expires to allow continued resource usage.

It includes the following main steps:

- **Request usage contract offer:** The _Consumer_ requests a usage contract offer based on a resource description, which the Consumer is authorized to find either in the local data space catalogue or through federated cross-data-space catalogue search (Business Process 6).
- **Verify access policies:** The _Provider_ verifies whether the _Consumer_ complies with the access policies defined in the selected resource description.
- **Verify resource consent status**: The _Provider_ verifies whether the resource consent status is active before providing a usage contract offer.
- **Verify existence usage contract:** The _Provider_ verifies whether the _Consumer_ already has an established usage contract in place for the desired resource from the data space catalogue.
- **Provide the usage contract offer to a Consumer:** The _Provider_ creates a usage contract offer in response to the request from the _Consumer_ and provide it to them.
- **Review usage contract offer:** The _Consumer_ reviews the usage contract offer and decides whether to agree or not.
- **Sign usage contract offer:** The _Consumer_ agrees to the usage contract offer and signs it.
- **Validate signed usage contract offer:** The _Provider_ verifies that the _Consumer_ has formally agreed to the usage contract offer, by verifying whether they have signed the usage contract offer.
- **Sign usage contract offer:** If the validation is successful, the _Provider_ signs the usage contract offer and it is made available for Consumer and for Provider as the usage contract with the signatures from both parties.

Note: While the possibility of usage contract negotiation has been discussed, it is not a current requirement in this process. We have prioritised other areas for initial implementation and will re-evaluate the need for negotiation as our business requirements develop.

##### Actors

The following actors are involved:

- _Consumer_
- _Provider: Infrastructure_, _Application_ or _Data Provider_.

##### Assumptions

The following assumptions are made:

- The _Consumer_ requests a usage contract offer based on a resource description corresponding to a desired resource either from the local data space catalogue or from a federated data space catalogue discovered through federated cross-data-space catalogue search.

##### Prerequisites

The following prerequisites must be fulfilled:

- **Data space is configured:** The _Governance Authority_ has configured the data space catalogue with the corresponding vocabulary and schemas to have the general structure of a resource description, contract clauses, and other vital components (Business Process 2).
- **End-User authentication and authorisation:** The _End-User_ must be authenticated and possess the necessary roles and permissions to execute the process steps (Business Process 3B).
- **Resource description is present in the data space catalogue:** A resource description must be published in the data space catalogue for the _Consumer_ to find a resource in the data space catalogue (Business Process 5B). As such, it is assumed that the _Consumer_ has searched in the data space catalogue and found the resource description (Business Process 6).

In the case of contract establishment for resources from a federated catalogue:

- **Federation is configured**: Federation relationships between the participating data spaces are established and configured through Tier 2 federation and identity attribute mapping (Business Process 2D).
- **Federated catalogue search is configured**: Federated cross-data-space catalogue search is configured between federated Simpl-Open data spaces (Business Process 6 / R25).
- **Resource description is present in a federated data space catalogue**: The resource description is published in a federated data space catalogue and is discoverable according to the configured federation relationships and access policies.

##### Details

The following shows the detailed business process diagram and gives the step descriptions.

![BP07 - Detailed View - Consumer and Provider establish a Usage Contract for selected Catalogue items](media/BP07__Detailed-View-Consumer-and-Provider-establish-a-Usage-Contract-for-selected-Catalogue-items.bmp){width=843}

**Trigger usage contract for a resource**

The _Consumer_ initiates the request for a usage contract for a selected resource either from the local data space catalogue or from a federated data space catalogue.

**BP07.01 Request usage contract offer**

The _Consumer_ requests a usage contract offer based on on a resource description corresponding to a desired resource either from the local data space catalogue or discovered through federated cross-data-space catalogue search (Business Process 6).

**BP07.02 Verify access policies**

The _Provider_ verifies whether the _Consumer_ complies with the consumption access policies. The _Consumer_ is informed of non-compliance with access policies.

**BP07.03 Verify resource consent status**

The _Provider_ verifies whether the resource consent status is active before providing a usage contract offer.

**BP07.04 Verify existence usage contract**

The _Provider_ verifies whether the _Consumer_ already has an active and valid usage contract for the selected resource description for which they are requesting a usage contract. If such a contract exists, the _Consumer_ is informed that they may continue using their existing usage contract. Otherwise, the process continues with the establishment of a new usage contract offer.

**BP07.05 Provide usage contract offer to a Consumer**

The _Provider_ sets the usage contract expiration date and creates a usage contract offer in response to the _Consumer's r_equest and provide this usage contract offer to a _Consumer_.

**BP07.06 Review usage contract offer**

The _Consumer_ reviews the usage contract offer and decides whether to agree or not. The _Provider_ is notified about the _Consumer's_ rejection of the usage contract offer.

**BP07.07 Sign usage contract offer**

If the _Consumer_ agrees to the usage contract offer, they sign the usage contract offer.

**BP07.08 Store signed usage contract offer and provide it to a Provider**

The _Consumer_ securely stores the usage contract offer, signed by them, as part of their official business records for future reference, compliance, and operational needs. The _Consumer_ provides the signed usage contract offer to a _Provider_.

**BP07.09 Validate signed usage contract offer**

The _Provider_ verifies that the _Consumer_ has formally agreed to the usage contract offer, by verifying whether they have provided a signature to the usage contract offer. The _Consumer_ is notified in case the usage contract is not properly signed.

**BP07.10 Sign usage contract offer**

If the verification is successful, the _Provider_ signs the usage contract offer. From that point, when both parties have provided their signatures to the usage contract offer, it becomes a usage contract.

**BP07.11 Store usage contract and provide it to a Consumer**

The _Provider_ securely stores the finalised usage contract as part of their official business records for future reference, compliance, and operational needs. The _Provider_ provides the finalised usage contract to a Consumer.

**BP07.12 Validate signed usage contract**

The _Consumer_ verifies the _Provider's_ signature and the signed contract against the original usage contract request (from step BP07.01), to ensure consistency and accuracy.

**Outcomes**

- **Usage contract is established:** If all steps are completed successfully and both parties provided the signatures to the usage contract offer, the process is finalised, and the usage contract is available for both parties. Both parties are notified of the successful completion of the process. The _Consumer_ can now consume the resource according to the resource description from the usage contract, either within the same data space or across federated data spaces according to the configured federation relationships.
- **No usage contract established:** If any step fails or is rejected, the process is terminated, and no usage contract is established. Both parties are notified of the termination and the reason for it. This may occur in following cases:

    - Access policy restriction: The _Provider_ verifies whether the _Consumer_ complies with the access policies, and determines the _Consumer_ is not allowed to access the requested resource description according to the access policies (step BP07.02);
    - Resource consent restriction: The _Provider_ verifies whether the resource consent status is active before providing a usage contract offer, and determines _that the resource consent status is not active_ (step BP07.03).
    - Existing usage contract: The _Provider_ verifies whether the _Consumer_ already has an established usage contract in place for the selected resource description from the data space catalogue (step BP07.04);
    - Usage contract offer not accepted: The _Consumer_ reviews the usage contract offer and decides not to agree. (step BP07.06);
    - Usage contract offer not signed: The _Provider_ verifies that the _Consumer_ has not provided a signature to the usage contract offer (step BP07.09).

---

<!-- field: relations -->
## Relations

**Children**

- 🔗 [SIMPL-16690 - A Consumer requests a new usage contract offer](L1-SIMPL-16690/README.md) (L1 Requirement)
- 🔗 [SIMPL-16694 - A Provider verifies the request for a usage contract offer](L1-SIMPL-16694/README.md) (L1 Requirement)
- 🔗 [SIMPL-16697 - A Provider creates and provides the usage contract offer](L1-SIMPL-16697/README.md) (L1 Requirement)
- 🔗 [SIMPL-16702 - A Consumer reviews the usage contract offer](L1-SIMPL-16702/README.md) (L1 Requirement)
- 🔗 [SIMPL-16705 - A Consumer signs, stores and provide the usage contract offer](L1-SIMPL-16705/README.md) (L1 Requirement)
- 🔗 [SIMPL-16707 - A Provider validates the signed usage contract offer](L1-SIMPL-16707/README.md) (L1 Requirement)
- 🔗 [SIMPL-16718 - A Provider signs, stores and provides the usage contract to the Consumer](L1-SIMPL-16718/README.md) (L1 Requirement)
- 🔗 [SIMPL-16721 - A Consumer validates the signed usage contract](L1-SIMPL-16721/README.md) (L1 Requirement)

## What this folder holds

This page is the L0 item SIMPL-10770, which stands for the business process. Under it are 8 high-level requirements (L1), each with its detailed requirements (L2), the Epics that deliver them and the user stories that build them. In total **63 items:** 1 L0, 8 L1, 16 L2, 20 Epic, 18 User story.

| L1 | High-level requirement | Items under it |
| --- | --- | --- |
| [SIMPL-16690](L1-SIMPL-16690/README.md) | A Consumer requests a new usage contract offer | 4 |
| [SIMPL-16694](L1-SIMPL-16694/README.md) | A Provider verifies the request for a usage contract offer | 7 |
| [SIMPL-16697](L1-SIMPL-16697/README.md) | A Provider creates and provides the usage contract offer | 10 |
| [SIMPL-16702](L1-SIMPL-16702/README.md) | A Consumer reviews the usage contract offer | 8 |
| [SIMPL-16705](L1-SIMPL-16705/README.md) | A Consumer signs, stores and provide the usage contract offer | 7 |
| [SIMPL-16707](L1-SIMPL-16707/README.md) | A Provider validates the signed usage contract offer | 5 |
| [SIMPL-16718](L1-SIMPL-16718/README.md) | A Provider signs, stores and provides the usage contract to the Consumer | 9 |
| [SIMPL-16721](L1-SIMPL-16721/README.md) | A Consumer validates the signed usage contract | 4 |

## Tree

Every item, with its level and title. Expand an item to see what is under it. User stories also show how far their development is: Planned, In development or Developed.

<details open>
<summary><a href="README.md">SIMPL-10770</a> <b>L0</b> · BP07 – Consumer and Provider establish a usage contract for selected catalogue items</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-16690/README.md">SIMPL-16690</a> <b>L1</b> · A Consumer requests a new usage contract offer</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-16690/L2-SIMPL-16689/README.md">SIMPL-16689</a> <b>L2</b> · A Consumer initiates the request for a usage contract offer</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-16690/L2-SIMPL-16689/Epic-SIMPL-16196/README.md">SIMPL-16196</a> <b>Epic</b> · Consumer initiates the request for a usage contract offer</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-16690/L2-SIMPL-16689/Epic-SIMPL-16196/Story-SIMPL-21924/README.md">SIMPL-21924</a> <b>User story</b> · [UI] Consumer requests a contract offer for using a resource via UI · <i>Planned</i></div>
</blockquote>
</details>
<div>&emsp;&thinsp;<a href="L1-SIMPL-16690/L2-SIMPL-16689/Epic-SIMPL-28191/README.md">SIMPL-28191</a> <b>Epic</b> · A Consumer establishes a usage contract with a Provider [Extension federation]</div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-16694/README.md">SIMPL-16694</a> <b>L1</b> · A Provider verifies the request for a usage contract offer</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-16694/L2-SIMPL-16692/README.md">SIMPL-16692</a> <b>L2</b> · A Provider verifies the access policies</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-16694/L2-SIMPL-16692/Epic-SIMPL-16197/README.md">SIMPL-16197</a> <b>Epic</b> · Provider verifies the access policies</div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-16694/L2-SIMPL-16693/README.md">SIMPL-16693</a> <b>L2</b> · A Provider verifies existence of a usage contract</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-16694/L2-SIMPL-16693/Epic-SIMPL-16198/README.md">SIMPL-16198</a> <b>Epic</b> · Provider verifies existence of a usage contract</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-16694/L2-SIMPL-16693/Epic-SIMPL-16198/Story-SIMPL-19824/README.md">SIMPL-19824</a> <b>User story</b> · [API] - API to verify existing usage contract · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-16694/L2-SIMPL-29979/README.md">SIMPL-29979</a> <b>L2</b> · A Provider verifies the resource consent status</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-16694/L2-SIMPL-29979/Epic-SIMPL-29980/README.md">SIMPL-29980</a> <b>Epic</b> · A Provider verifies the resource consent status before creating a usage contract offer</div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-16697/README.md">SIMPL-16697</a> <b>L1</b> · A Provider creates and provides the usage contract offer</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-16697/L2-SIMPL-16695/README.md">SIMPL-16695</a> <b>L2</b> · A Provider creates the usage contract offer</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-16697/L2-SIMPL-16695/Epic-SIMPL-16199/README.md">SIMPL-16199</a> <b>Epic</b> · Provider creates the usage contract offer</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-16697/L2-SIMPL-16695/Epic-SIMPL-16199/Story-SIMPL-19829/README.md">SIMPL-19829</a> <b>User story</b> · Provider creates the usage contract offer using Contract Manager API · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-16697/L2-SIMPL-16695/Epic-SIMPL-16199/Story-SIMPL-22678/README.md">SIMPL-22678</a> <b>User story</b> · Provider prepares a human-readable usage contract offer using Contract Manager · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-16697/L2-SIMPL-16695/Epic-SIMPL-16199/Story-SIMPL-22679/README.md">SIMPL-22679</a> <b>User story</b> · Provider calculates a hash of the human-readable usage contract using Contract Manager · <i>Developed</i></div>
</blockquote>
</details>
<div>&emsp;&thinsp;<a href="L1-SIMPL-16697/L2-SIMPL-16695/Epic-SIMPL-29119/README.md">SIMPL-29119</a> <b>Epic</b> · Provider creates the usage contract offer [Extension]</div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-16697/L2-SIMPL-16696/README.md">SIMPL-16696</a> <b>L2</b> · A Provider provides the usage contract offer to a Consumer</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-16697/L2-SIMPL-16696/Epic-SIMPL-16200/README.md">SIMPL-16200</a> <b>Epic</b> · Provider provides the usage contract offer to Consumer</div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-16697/L2-SIMPL-29981/README.md">SIMPL-29981</a> <b>L2</b> · A Provider creates and links a contract consent assertion to the usage contract offer</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-16697/L2-SIMPL-29981/Epic-SIMPL-29982/README.md">SIMPL-29982</a> <b>Epic</b> · A Provider creates and links a contract consent assertion to the usage contract offer if the resource description has a contract consent policy</div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-16702/README.md">SIMPL-16702</a> <b>L1</b> · A Consumer reviews the usage contract offer</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-16702/L2-SIMPL-16700/README.md">SIMPL-16700</a> <b>L2</b> · A Consumer reviews the usage contract offer</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-16702/L2-SIMPL-16700/Epic-SIMPL-16240/README.md">SIMPL-16240</a> <b>Epic</b> · Consumer reviews the usage contract offer</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-16702/L2-SIMPL-16700/Epic-SIMPL-16240/Story-SIMPL-30959/README.md">SIMPL-30959</a> <b>User story</b> · A Consumer consults an overview of their usage contracts via UI · <i>In development</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-16702/L2-SIMPL-16700/Epic-SIMPL-16240/Story-SIMPL-30960/README.md">SIMPL-30960</a> <b>User story</b> · A Consumer consults the details of a usage contract via UI · <i>Planned</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-16702/L2-SIMPL-16700/Epic-SIMPL-16240/Story-SIMPL-35692/README.md">SIMPL-35692</a> <b>User story</b> · Contract UI backend will terminate unsigned contract offers after X days · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-16702/L2-SIMPL-32396/README.md">SIMPL-32396</a> <b>L2</b> · A Consumer accepts or rejects a usage contract offer</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-16702/L2-SIMPL-32396/Epic-SIMPL-32398/README.md">SIMPL-32398</a> <b>Epic</b> · A Consumer makes a decision about a usage contract offer and informs the Provider</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-16702/L2-SIMPL-32396/Epic-SIMPL-32398/Story-SIMPL-32505/README.md">SIMPL-32505</a> <b>User story</b> · A Consumer accepts a usage contract offer via UI · <i>In development</i></div>
</blockquote>
</details>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-16705/README.md">SIMPL-16705</a> <b>L1</b> · A Consumer signs, stores and provide the usage contract offer</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-16705/L2-SIMPL-16703/README.md">SIMPL-16703</a> <b>L2</b> · A Consumer signs the usage contract offer</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-16705/L2-SIMPL-16703/Epic-SIMPL-16203/README.md">SIMPL-16203</a> <b>Epic</b> · Consumer signs the usage contract offer</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-16705/L2-SIMPL-16703/Epic-SIMPL-16203/Story-SIMPL-5130/README.md">SIMPL-5130</a> <b>User story</b> · Sign contract agreement · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-16705/L2-SIMPL-16703/Epic-SIMPL-16203/Story-SIMPL-21928/README.md">SIMPL-21928</a> <b>User story</b> · Consumer signs the usage contract offer received from a Provider · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-16705/L2-SIMPL-16704/README.md">SIMPL-16704</a> <b>L2</b> · A Consumer stores the signed usage contract offer and provide it to the Provider</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-16705/L2-SIMPL-16704/Epic-SIMPL-16204/README.md">SIMPL-16204</a> <b>Epic</b> · Consumer stores the signed usage contract offer</div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-16705/L2-SIMPL-16704/Epic-SIMPL-18636/README.md">SIMPL-18636</a> <b>Epic</b> · Consumer provides the signed usage contract offer to the Provider</div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-16707/README.md">SIMPL-16707</a> <b>L1</b> · A Provider validates the signed usage contract offer</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-16707/L2-SIMPL-16706/README.md">SIMPL-16706</a> <b>L2</b> · A Provider validates the signed usage contract offer</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-16707/L2-SIMPL-16706/Epic-SIMPL-16206/README.md">SIMPL-16206</a> <b>Epic</b> · Provider validates signed usage contract offer</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-16707/L2-SIMPL-16706/Epic-SIMPL-16206/Story-SIMPL-19933/README.md">SIMPL-19933</a> <b>User story</b> · Provider Contract Manager to validate the usage contract offer signed by the Consumer · <i>In development</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-16707/L2-SIMPL-16706/Epic-SIMPL-18638/README.md">SIMPL-18638</a> <b>Epic</b> · Provider notifies Consumer about incorrectly signed usage contract offer</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-16707/L2-SIMPL-16706/Epic-SIMPL-18638/Story-SIMPL-21966/README.md">SIMPL-21966</a> <b>User story</b> · Provider notifies Consumer about incorrectly signed usage contract offer · <i>In development</i></div>
</blockquote>
</details>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-16718/README.md">SIMPL-16718</a> <b>L1</b> · A Provider signs, stores and provides the usage contract to the Consumer</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-16718/L2-SIMPL-16716/README.md">SIMPL-16716</a> <b>L2</b> · A Provider signs the usage contract offer</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-16718/L2-SIMPL-16716/Epic-SIMPL-16207/README.md">SIMPL-16207</a> <b>Epic</b> · Provider signs the usage contract offer</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-16718/L2-SIMPL-16716/Epic-SIMPL-16207/Story-SIMPL-19934/README.md">SIMPL-19934</a> <b>User story</b> · Provider signs the received contract previously signed by the Consumer · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-16718/L2-SIMPL-16717/README.md">SIMPL-16717</a> <b>L2</b> · A Provider stores the signed usage contract</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-16718/L2-SIMPL-16717/Epic-SIMPL-16208/README.md">SIMPL-16208</a> <b>Epic</b> · Provider stores signed usage contract</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-16718/L2-SIMPL-16717/Epic-SIMPL-16208/Story-SIMPL-5297/README.md">SIMPL-5297</a> <b>User story</b> · Store Usage Contract · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-16718/L2-SIMPL-16717/Epic-SIMPL-16208/Story-SIMPL-19938/README.md">SIMPL-19938</a> <b>User story</b> · Provider stores signed usage contract securely in digital wallet · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-16718/L2-SIMPL-16719/README.md">SIMPL-16719</a> <b>L2</b> · A Provider provides the signed usage contract to a Consumer</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-16718/L2-SIMPL-16719/Epic-SIMPL-16209/README.md">SIMPL-16209</a> <b>Epic</b> · Provider provides the signed usage contract to Consumer</div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-16721/README.md">SIMPL-16721</a> <b>L1</b> · A Consumer validates the signed usage contract</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-16721/L2-SIMPL-16720/README.md">SIMPL-16720</a> <b>L2</b> · A Consumer validates the signed usage contract</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-16721/L2-SIMPL-16720/Epic-SIMPL-16210/README.md">SIMPL-16210</a> <b>Epic</b> · Consumer validates signed usage contract</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-16721/L2-SIMPL-16720/Epic-SIMPL-16210/Story-SIMPL-19927/README.md">SIMPL-19927</a> <b>User story</b> · Consumer stores signed usage contract securely in digital wallet · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-16721/L2-SIMPL-16720/Epic-SIMPL-16210/Story-SIMPL-21948/README.md">SIMPL-21948</a> <b>User story</b> · Consumer validates the usage contract signed by the Provider · <i>In development</i></div>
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
