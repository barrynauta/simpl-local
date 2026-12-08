> **Simpl-Open requirements.** [Requirements index](../README.md) · [PBI Browser](../pbi-browser.md#pbi-browser) · [Traceability Tree](../pbi-browser.md#traceability-tree)

<!--
key: SIMPL-26074
type: L0 Requirement
summary: SA09 - Data Provider manages consent assertions
status: In Progress
priority: Low
published: "Yes"
requirement_type: [Functional]
requirement_version: "1.0"
children: [SIMPL-26083, SIMPL-27082]
created: 2026-04-08
updated: 2026-12-06
-->

# SA09 - Data Provider manages consent assertions

> **Trace:** [Requirements](../README.md) › SA09 · SIMPL-26074 (L0)
>
> **L0 Requirement** · PUBLISHED IN WEB SITE: **Yes** · Requirement Type: **Functional**
>
> **See also:** [Business process description](business-process.md)

<!-- field: description -->
## Description

SA09: \[REDACTED\]

---

<!-- field: linked_page -->
## SA09 Data Provider manages consent assertions

##### Overview

This supporting activity describes the set of operations available to a _Data Provider_ within Simpl-Open to create, manage, and revoke consent assertions linked to their data resources. A consent assertion is the technical entity that represents the current validity of the consent given by Data Subjects for the processing of their personal data in relation to a specific dataset. Its status directly drives access control decisions within the data space, ensuring that resource consumption aligns with the current consent status as represented within Simpl-Open.

Consent assertions can be of two types:

- RESOURCE assertions, which govern access for all Consumers linked to a resource description.
- CONTRACT assertions, which are instantiated automatically during contract negotiation and linked to a specific contract.

Consent assertions do not follow an internal hierarchy. RESOURCE and CONTRACT assertions are siblings that operate independently. Their scope is determined by the entity they are linked to: a RESOURCE assertion applies to all Consumers of a resource description, while a CONTRACT assertion applies exclusively to the Consumer bound by a specific contract. A Data Provider can therefore restrict access for a single Consumer by withdrawing their CONTRACT assertion, without affecting any other Consumer. Both assertion types can coexist on the same resource description: the RESOURCE assertion is linked directly to the resource description, while the CONTRACT assertion is created during contract negotiation and bound to both the resource description and a specific contract.

The management of consent assertions is performed by an End User of Simpl-Open, either through the platform UI or via protected APIs that allow integration with an organisation's external consent platform. Any change to the status of a consent assertion is audited by Simpl-Open and must include a reason.

When a Data Subject withdraws their consent and the dataset is impacted, the Data Controller is responsible for reflecting this change within Simpl-Open by updating the status of the relevant consent assertion accordingly.

Consent withdrawal is not a permanent action. A withdrawn assertion can be reactivated if the consent basis is restored. Simpl-Open is responsible for notifying all affected Consumers whenever the status of a consent assertion changes:

- **Withdrawal:** Consumers are informed that the dataset is no longer available for consumption. The withdrawal can also be temporary, lasting for the time required for the provider to clean up the dataset and make it available again after removing data subject information. In this case, the withdrawal operation is notified to the consumer, also indicating that the resource may become available in a new version in the future.
- **Reactivation:** Consumers are informed that the consent basis has been restored by the Data Controller and that a new compliant version of the dataset is available for ingestion according to the contractual obligations established during contract negotiation.

**Relationship with other Business Processes:**

This supporting activity provides no standalone value. It provides some of the steps required for the consent assertions to be used within the business process related to managing resource descriptions and checking assertion statuses during contract establishment and consumption. Specifically:

- BP05B – Provider manages resource descriptions - During creation, the resource description can be linked to an existing resource consent assertion. The BP will also describe the presence of consent policies that will outline the need to create a contract consent assertion during contract establishment. The supporting activity step that outlines consent assertion creation will be referenced in this business process.
- BP07 - Consumer and Provider establish a usage contract for selected catalogue items - If a dedicated consent policy is linked to the resource description during creation, a contract consent assertion is created and linked to the contract during contract establishment. The supporting activity step outlining consent assertion creation will be referenced in this BP. Additionally, when a resource consent assertion is revoked, contract establishment cannot take place for the related resource consent assertion.
- BP09A – Consumer consumes a data resource from a Provider - Consent assertion statuses are checked before allowing consumption to consumers.

![SA09 High Level - Manage consent assertions](media/SA09__High-Level-Manage-consent-assertions.jpg)

##### Actors

The actors involved in this process are:

- _Participant_ representatives with the role required to manage the assertions.

##### Assumptions

- Simpl-Open does not manage or own data; the Data Controller role is fulfilled entirely by the participant's own organisation.
- Simpl-Open does not manage or validate GDPR consent; participants remain responsible for maintaining consent records in their own systems. Simpl-Open only manages technical representations (consent assertions) provided by participantsSimpl-Open does not maintain mappings between datasets and individual Data Subjects. It relies on the Data Controller to manage such mappings and to update consent assertions accordingly.

##### Prerequisites

The following prerequisites must be fulfilled:

- **Data Provider onboarded:** The _Data Provider_ must be successfully onboarded (Business Process 3A).

##### Details

![SA09 Detailed Level - Manage consent assertions](media/SA09__Detailed-Level-Manage-consent-assertions.jpg)

 **Trigger consent assertion configuration**

The _Data Provider_ user initiates the consent assertion management activity for which the consent configuration action is required.

**SA09.01 Create resource consent assertion**

The Data Provider creates a consent assertion of type RESOURCE, governing access for all Consumers bound to the resource description, and of type CONTRACT, governing dataset consumption exclusively for the Consumer involved in a specific contract. In both cases, the assertion is set to ACTIVE status upon creation and its status is considered during policy enforcement and contract validation when determining access for Consumers. The RESOURCE assertion is linked directly to a Resource Description, while the CONTRACT assertion is instantiated during contract negotiation when the resource description is configured to require a per-contract consent assertion.

**SA09.02 - Withdraw consent assertion**

The _Data Provider,_ withdraws a consent assertion by changing its status to WITHDRAWN. The withdrawal must always include a reason and is fully audited.

**SA09.03 - Reactivate consent assertion**

The _Data Provider_, or an authorised external application, restores a previously withdrawn consent assertion to ACTIVE status, providing a reason for the reactivation, triggering the notification of all Consumers bound to the assertion that the dataset is once again available for consumption.

**SA09.04 - Notify consent assertion status change**

The _Data Provider_ notifies all Consumers bound to the consent assertion whenever its status changes, informing them that the dataset is no longer available for consumption in the event of a withdrawal, or that a new compliant version is available for ingestion in the event of a reactivation.

**Consent assertion configured**

The consent assertion has been successfully configured.

**Consent assertion withdrawn**

The consent assertion has been successfully withdrawn.

**Consent assertion reactivated**

The consent assertion has been successfully reactivated after a previous withdrawal.

---

<!-- field: relations -->
## Relations

**Children**

- 🔗 [SIMPL-26083 - Data Provider manages consent assertion status changes](L1-SIMPL-26083/README.md) (L1 Requirement)
- 🔗 [SIMPL-27082 - Data Provider manages consent assertions for shared data resources](L1-SIMPL-27082/README.md) (L1 Requirement)

## What this folder holds

This page is the L0 item SIMPL-26074, which stands for the business process. Under it are 2 high-level requirements (L1), each with its detailed requirements (L2), the Epics that deliver them and the user stories that build them. In total **37 items:** 1 L0, 2 L1, 4 L2, 6 Epic, 24 User story.

| L1 | High-level requirement | Items under it |
| --- | --- | --- |
| [SIMPL-26083](L1-SIMPL-26083/README.md) | Data Provider manages consent assertion status changes | 7 |
| [SIMPL-27082](L1-SIMPL-27082/README.md) | Data Provider manages consent assertions for shared data resources | 27 |

## Tree

Every item, with its level and title. Expand an item to see what is under it. User stories also show how far their development is: Planned, In development or Developed.

<details open>
<summary><a href="README.md">SIMPL-26074</a> <b>L0</b> · SA09 - Data Provider manages consent assertions</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-26083/README.md">SIMPL-26083</a> <b>L1</b> · Data Provider manages consent assertion status changes</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-26083/L2-SIMPL-27195/README.md">SIMPL-27195</a> <b>L2</b> · Data Provider withdraws and reactivates consent assertions</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-26083/L2-SIMPL-27195/Epic-SIMPL-27206/README.md">SIMPL-27206</a> <b>Epic</b> · Data Provider withdraws and reactivates consent assertions</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-26083/L2-SIMPL-27195/Epic-SIMPL-27206/Story-SIMPL-28591/README.md">SIMPL-28591</a> <b>User story</b> · [API] Data Provider updates consent assertion status · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-26083/L2-SIMPL-27195/Epic-SIMPL-27206/Story-SIMPL-28592/README.md">SIMPL-28592</a> <b>User story</b> · [API] Data Provider returns consent assertion status · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-26083/L2-SIMPL-27195/Epic-SIMPL-27206/Story-SIMPL-28599/README.md">SIMPL-28599</a> <b>User story</b> · [UI] Data Provider updates consent assertion status from consent assertion details page · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-26083/L2-SIMPL-27195/Epic-SIMPL-27206/Story-SIMPL-29116/README.md">SIMPL-29116</a> <b>User story</b> · [UI] Data Provider updates consent assertion status from consent assertion list · <i>Developed</i></div>
</blockquote>
</details>
<div>&emsp;&thinsp;<a href="L1-SIMPL-26083/L2-SIMPL-27195/Epic-SIMPL-27207/README.md">SIMPL-27207</a> <b>Epic</b> · Data Provider notifies Consumers upon consent assertion status change</div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-27082/README.md">SIMPL-27082</a> <b>L1</b> · Data Provider manages consent assertions for shared data resources</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-27082/L2-SIMPL-27154/README.md">SIMPL-27154</a> <b>L2</b> · Data Provider creates resource consent assertions for shared data resources</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-27082/L2-SIMPL-27154/Epic-SIMPL-27203/README.md">SIMPL-27203</a> <b>Epic</b> · Data Provider creates a resource consent assertion</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-27082/L2-SIMPL-27154/Epic-SIMPL-27203/Story-SIMPL-28589/README.md">SIMPL-28589</a> <b>User story</b> · [API] Data Provider creates a resource consent assertion · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-27082/L2-SIMPL-27154/Epic-SIMPL-27203/Story-SIMPL-28598/README.md">SIMPL-28598</a> <b>User story</b> · [UI] Data Provider creates a resource consent assertion · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-27082/L2-SIMPL-27154/Epic-SIMPL-27203/Story-SIMPL-28808/README.md">SIMPL-28808</a> <b>User story</b> · [API][IMPROVEMENT] Simpl-Open user to retrieve participant details · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-27082/L2-SIMPL-27155/README.md">SIMPL-27155</a> <b>L2</b> · Data Provider creates contract consent assertions for shared data resources</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-27082/L2-SIMPL-27155/Epic-SIMPL-27204/README.md">SIMPL-27204</a> <b>Epic</b> · Data Provider creates a contract consent assertion</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-27082/L2-SIMPL-27155/Epic-SIMPL-27204/Story-SIMPL-28590/README.md">SIMPL-28590</a> <b>User story</b> · [API] Data Provider creates a contract consent assertion · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-27082/L2-SIMPL-27156/README.md">SIMPL-27156</a> <b>L2</b> · Data Provider consults and updates existing consent assertions</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-27082/L2-SIMPL-27156/Epic-SIMPL-27205/README.md">SIMPL-27205</a> <b>Epic</b> · Data Provider consults and updates consent assertions</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-27082/L2-SIMPL-27156/Epic-SIMPL-27205/Story-SIMPL-28593/README.md">SIMPL-28593</a> <b>User story</b> · [API] Data provider updates consent assertion · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-27082/L2-SIMPL-27156/Epic-SIMPL-27205/Story-SIMPL-28594/README.md">SIMPL-28594</a> <b>User story</b> · [API] Data Provider lists and filters consent assertions · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-27082/L2-SIMPL-27156/Epic-SIMPL-27205/Story-SIMPL-28595/README.md">SIMPL-28595</a> <b>User story</b> · [API] Data provider retrieve the details of a consent assertion · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-27082/L2-SIMPL-27156/Epic-SIMPL-27205/Story-SIMPL-28600/README.md">SIMPL-28600</a> <b>User story</b> · [UI] Data Provider updates consent assertion · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-27082/L2-SIMPL-27156/Epic-SIMPL-27205/Story-SIMPL-28601/README.md">SIMPL-28601</a> <b>User story</b> · [UI] Data Provider lists and filters consent assertions · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-27082/L2-SIMPL-27156/Epic-SIMPL-27205/Story-SIMPL-28602/README.md">SIMPL-28602</a> <b>User story</b> · [UI] Data provider shows the details of a consent assertion · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-27082/L2-SIMPL-27156/Epic-SIMPL-27205/Story-SIMPL-29955/README.md">SIMPL-29955</a> <b>User story</b> · [API][IMPROVEMENT] Data provider configures the maximum amount of metadata key-value pairs for a consent assertion · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-27082/L2-SIMPL-27156/Epic-SIMPL-27205/Story-SIMPL-30219/README.md">SIMPL-30219</a> <b>User story</b> · [UI][IMPROVEMENT] Add creation date and update date to consent assertion list · <i>Developed</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-27082/L2-SIMPL-27156/Epic-SIMPL-30295/README.md">SIMPL-30295</a> <b>Epic</b> · Data provider manages consent assertions - Improvement</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-27082/L2-SIMPL-27156/Epic-SIMPL-30295/Story-SIMPL-30081/README.md">SIMPL-30081</a> <b>User story</b> · [API][IMPROVEMENT] Allow user responsible for self description to read and update the status of a resource consent assertion · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-27082/L2-SIMPL-27156/Epic-SIMPL-30295/Story-SIMPL-30214/README.md">SIMPL-30214</a> <b>User story</b> · [UI][IMPROVEMENT] Allow user responsible for self description to read and update the status of a resource consent assertion · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-27082/L2-SIMPL-27156/Epic-SIMPL-30295/Story-SIMPL-30297/README.md">SIMPL-30297</a> <b>User story</b> · [API][IMPROVEMENT] Allow user responsible for contract management to read and update the status of a contract consent assertion · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-27082/L2-SIMPL-27156/Epic-SIMPL-30295/Story-SIMPL-30298/README.md">SIMPL-30298</a> <b>User story</b> · [UI][IMPROVEMENT] Allow user responsible for contract management to read and update the status of a contract consent assertion · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-27082/L2-SIMPL-27156/Epic-SIMPL-30295/Story-SIMPL-30300/README.md">SIMPL-30300</a> <b>User story</b> · [API][IMPROVEMENT] User responsible for self description gets catalogue UI filter url in a resource consent assertion · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-27082/L2-SIMPL-27156/Epic-SIMPL-30295/Story-SIMPL-30310/README.md">SIMPL-30310</a> <b>User story</b> · [UI][IMPROVEMENT] User responsible for self description views catalogue UI link in a resource consent assertion · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-27082/L2-SIMPL-27156/Epic-SIMPL-30295/Story-SIMPL-30311/README.md">SIMPL-30311</a> <b>User story</b> · [API][IMPROVEMENT] User responsible for managing contracts gets contract UI filter url in a contract consent assertion · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-27082/L2-SIMPL-27156/Epic-SIMPL-30295/Story-SIMPL-30312/README.md">SIMPL-30312</a> <b>User story</b> · [UI][IMPROVEMENT] User responsible for managing contracts gets views contract UI filter url in a contract consent assertion · <i>Developed</i></div>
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
