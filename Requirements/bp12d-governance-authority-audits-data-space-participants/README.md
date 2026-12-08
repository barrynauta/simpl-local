> **Simpl-Open requirements.** [Requirements index](../README.md) · [PBI Browser](../pbi-browser.md#pbi-browser) · [Traceability Tree](../pbi-browser.md#traceability-tree)

<!--
key: SIMPL-10779
type: L0 Requirement
summary: "BP12D – Governance Authority audits data space Participants"
status: In Progress
priority: Low
impact_on: Business
published: "Yes"
requirement_type: [Functional]
requirement_version: "1.0"
children: [SIMPL-24464, SIMPL-24470, SIMPL-24472, SIMPL-24474, SIMPL-24477, SIMPL-24479, SIMPL-24482, SIMPL-24488]
created: 2025-02-26
updated: 2026-12-01
-->

# BP12D – Governance Authority audits data space Participants

> **Trace:** [Requirements](../README.md) › BP12D · SIMPL-10779 (L0)
>
> **L0 Requirement** · PUBLISHED IN WEB SITE: **Yes** · Requirement Type: **Functional** · Impact on: **Business**
>
> **See also:** [Business process description](business-process.md)

<!-- field: description -->
## Description

Description of BP12D: BP12D Governance Authority audits data space Participants - SIMPL - Confluence

---

<!-- field: linked_page -->
## BP12D – Governance Authority audits data space Participants

##### Overview

This business process outlines the activities that enable the _Governance Authority_ to monitor compliance with established audit rules. The Governance Authority publishes audit rules that operationalise compliance requirements and specify the logs and metrics that Participants must provide as evidence of adherence.

It also covers the activities that enable the Governance Authority to monitor how their data space is used, including statistics on usage contract activity such as the number of active vs. expired usage contracts, usage contracts per Participant, usage contract renewal rate, and usage contracts revoked.
The required audit data is formally defined within the published audit rules for each Participant type, which state which logs and/or metrics must be supplied, along with the required format and level of aggregation. It also includes audit data derived from usage contracts, with the required statistics to be defined by the Governance Authority in the audit rule. In exceptional cases, the _Governance Authority_ may request additional audit data for ad‑hoc audits.

Audit data is generated from the logs and metrics in the central log repository or from data related to usage contracts of each _Participant’s_ Simpl‑Open agent based on aggregations and provided to the Governance Authority.

Audit dashboards and reports are used to generate insights actions of audited Participants related to the audit rules. This workflow applies to all _Participants_, namely _Consumers_, _Providers_, and the _Governance Authority_.

It includes the following main steps:

- **Manage audit rules:** Create, update and delete of audit rules and the required logs and metrics or usage contract data (and the required aggregations) to check the audit rules. The audit rules are published for all data space _Participants_ and they are notified in case of changes to audit rules;
- **Request audit data from Participants for ad-hoc audits:** Exchange of information follows the _Governance Authority_ requests for ad-hoc audit data to _Participants_;

- **Create and use audit dashboards:** Compile audit data into the custom dashboards for the purpose of standard auditing and ad-hoc audits;
- **Participants provide audit data to the Governance Authority:** Define aggregations for sharing audit data and provide them to the _Governance Authority_ through their Simpl-Open agent;

- **Create and use audit reports:** Compile the audit data into reports to provide insights;

- **Generate audit alerts:** Alerts are generated based on the configured specific conditions for the audit data from the audit log repository.

##### Actors

The following actors are involved:

- _Governance Authority_
- _Provider_
- _Consumer_

In the diagrams, they will be described as _Participant_.

##### Assumptions

The following assumptions are made:

- The Simpl-Open agent is configured to capture all types of logs and metrics in the central log repository of each _Participant_.
- The Simpl-Open agent is configured to persist audit data in the audit logs repository.
- A solution is in place to exchange the audit data between the _Governance Authority_ and the _Participants_.
- A solution is in place for monitoring, alerting and visualising of the data from the audit logs repository.

##### Prerequisites

The prerequisites for this workflow are outlined below. These prerequisites must be met to enable the process to occur:

- **Data space is configured:** The _Governance Authority_ has configured the data space catalogue with the corresponding vocabulary and schemas to have the general structure of a resource description, contract clauses, and other vital components (Business Process 2).
- **Participant onboarded:** Before the _Participant_ can perform their auditing tasks, they should have successfully completed the onboarding business process (Business Process 3A).

##### Details

The following shows the detailed business process diagram and gives the step descriptions.

![BP12D Governance Authority audits data space Participants](media/BP12D__Governance-Authority-audits-data-space-Participants.bmp){width=625}

**Trigger audit of a Participant**

**BP12D.01 Manage audit rules**

The _Governance Authority_ establishes the audit rules and the audit data requirements, that specify the data that must be provided to verify compliance with those rules. At this step, the audit rules are created, updated and deleted, when the required audit data together with the required aggregations, are no longer needed to check the audit rules.

**BP12D.02 Notify all Participants about changes to audit rules**

The _Governance Authority_ notifies all _Participants_ about the new and updated audit rules and audit data requirements in case of changes to the audit rules. These are published for _Participants_ and data space applicants.

**BP12D.03 Request audit data from Participants for ad-hoc audits**

The _Governance Authority_ requests additional audit data (including the audit data requirements) for ad-hoc audits from the _Participants_ and _Participants_ can reply to ask for clarifications.

**BP12D.04 Provide requested audit data**

Based on the established audit rules and ad-hoc request, a _Participant_ defines the required audit data aggregations for providing audit data to the Governance Authority through their Simpl-Open agent.

**BP12D.05 Persist audit data**

The _Governance Authority persists_ the audit data provided by the Participants in their audit repository.

**BP12D.06 Create and use audit dashboards**

The _Governance Authority_ creates and configures custom dashboards by compiling the audit data for the purpose of standard auditing and ad-hoc audits.

**BP12D.07 Create and use audit reports**

The _Governance Authority_ creates reports to audit _Participants_ of the data space regarding their actions related to both the standard audit rules and the ad-hoc audits. The audit reports are created via UI based on the audit data from the audit repository.

**BP12D.08 Generate audit alerts**

The _Governance Authority_ creates and configures audit alerts based on the audit data from the audit repository in accordance with the standard audit rules. When an anomaly related to these audit rules is detected in a _Participant’s_ actions, the corresponding alert is automatically sent to the configured recipient and stored in the alert repository of the _Governance Authority’s_ Simpl-Open agent.

**Outcomes**

- **Visualise and analyse audit dashboards:** Audit custom dashboards are created exclusively for standard audits and ad‑hoc audits, with separate dashboards for each type of data collected based on the predefined and agreed audit rules.
- **Visualise and analyse audit alerts:** Audit alerts are shared with the assigned recipients as they occur and stored in the alert repository of the Simpl-Open agent. The audit data is stored in a consistent and accessible format in the audit repository, making them available for further investigation of the raised alerts.
- **Visualise and analyse audit reports:** The audit data is stored in a consistent and accessible format in the audit repository for performing ad-hoc analysis supported by queries and aggregated views (e.g., table, diagrams, etc.) of the collected audit data to identify patterns, trends, and anomalies (example of who is doing this: IT admin of the Simpl-Open agent).

---

<!-- field: relations -->
## Relations

**Children**

- 🔗 [SIMPL-24464 - The Governance Authority manages audit rules](L1-SIMPL-24464/README.md) (L1 Requirement)
- 🔗 [SIMPL-24470 - A Participant consults audit rules](L1-SIMPL-24470/README.md) (L1 Requirement)
- 🔗 [SIMPL-24472 - The Governance Authority initiates an ad-hoc audit ](L1-SIMPL-24472/README.md) (L1 Requirement)
- 🔗 [SIMPL-24474 - A Participant provides audit data to the Governance Authority](L1-SIMPL-24474/README.md) (L1 Requirement)
- 🔗 [SIMPL-24477 - The Governance Authority persists audit data from Participants](L1-SIMPL-24477/README.md) (L1 Requirement)
- 🔗 [SIMPL-24479 - The Governance Authority audits the actions of Participants related to audit rules](L1-SIMPL-24479/README.md) (L1 Requirement)
- 🔗 [SIMPL-24482 - The Governance Authority generates audit alerts about the actions of Participants related to audit rules](L1-SIMPL-24482/README.md) (L1 Requirement)
- 🔗 [SIMPL-24488 - The Governance Authority creates audit reports about the actions of Participants related to audit rules](L1-SIMPL-24488/README.md) (L1 Requirement)

## What this folder holds

This page is the L0 item SIMPL-10779, which stands for the business process. Under it are 8 high-level requirements (L1), each with its detailed requirements (L2), the Epics that deliver them and the user stories that build them. In total **56 items:** 1 L0, 8 L1, 18 L2, 21 Epic, 8 User story.

| L1 | High-level requirement | Items under it |
| --- | --- | --- |
| [SIMPL-24464](L1-SIMPL-24464/README.md) | The Governance Authority manages audit rules | 8 |
| [SIMPL-24470](L1-SIMPL-24470/README.md) | A Participant consults audit rules | 2 |
| [SIMPL-24472](L1-SIMPL-24472/README.md) | The Governance Authority initiates an ad-hoc audit  | 2 |
| [SIMPL-24474](L1-SIMPL-24474/README.md) | A Participant provides audit data to the Governance Authority | 11 |
| [SIMPL-24477](L1-SIMPL-24477/README.md) | The Governance Authority persists audit data from Participants | 3 |
| [SIMPL-24479](L1-SIMPL-24479/README.md) | The Governance Authority audits the actions of Participants related to audit rules | 6 |
| [SIMPL-24482](L1-SIMPL-24482/README.md) | The Governance Authority generates audit alerts about the actions of Participants related to audit rules | 11 |
| [SIMPL-24488](L1-SIMPL-24488/README.md) | The Governance Authority creates audit reports about the actions of Participants related to audit rules | 4 |

## Tree

Every item, with its level and title. Expand an item to see what is under it. User stories also show how far their development is: Planned, In development or Developed.

<details open>
<summary><a href="README.md">SIMPL-10779</a> <b>L0</b> · BP12D – Governance Authority audits data space Participants</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-24464/README.md">SIMPL-24464</a> <b>L1</b> · The Governance Authority manages audit rules</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-24464/L2-SIMPL-24465/README.md">SIMPL-24465</a> <b>L2</b> · The Governance Authority creates a new audit rule</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-24464/L2-SIMPL-24465/Epic-SIMPL-24847/README.md">SIMPL-24847</a> <b>Epic</b> · The Governance Authority creates a new audit rule</div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-24464/L2-SIMPL-24466/README.md">SIMPL-24466</a> <b>L2</b> ·  The Governance Authority updates an audit rule</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-24464/L2-SIMPL-24466/Epic-SIMPL-24848/README.md">SIMPL-24848</a> <b>Epic</b> · The Governance Authority updates an audit rule</div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-24464/L2-SIMPL-24467/README.md">SIMPL-24467</a> <b>L2</b> · The Governance Authority deactivates an audit rule</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-24464/L2-SIMPL-24467/Epic-SIMPL-24849/README.md">SIMPL-24849</a> <b>Epic</b> · The Governance Authority deactivates an audit rule</div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-24464/L2-SIMPL-24468/README.md">SIMPL-24468</a> <b>L2</b> · The Governance Authority notifies all Participants about changes to the audit rules</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-24464/L2-SIMPL-24468/Epic-SIMPL-24850/README.md">SIMPL-24850</a> <b>Epic</b> · The Governance Authority notifies all Participants about changes to the audit rules</div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-24470/README.md">SIMPL-24470</a> <b>L1</b> · A Participant consults audit rules</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-24470/L2-SIMPL-24471/README.md">SIMPL-24471</a> <b>L2</b> · A Participant consults audit rules</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-24470/L2-SIMPL-24471/Epic-SIMPL-24851/README.md">SIMPL-24851</a> <b>Epic</b> · A Participant consults audit rules</div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-24472/README.md">SIMPL-24472</a> <b>L1</b> · The Governance Authority initiates an ad-hoc audit </summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-24472/L2-SIMPL-24473/README.md">SIMPL-24473</a> <b>L2</b> · The Governance Authority requests audit data from Participants for ad-hoc audits</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-24472/L2-SIMPL-24473/Epic-SIMPL-24852/README.md">SIMPL-24852</a> <b>Epic</b> · The Governance Authority requests audit data from Participants for ad-hoc audits</div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-24474/README.md">SIMPL-24474</a> <b>L1</b> · A Participant provides audit data to the Governance Authority</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-24474/L2-SIMPL-24475/README.md">SIMPL-24475</a> <b>L2</b> · A Participant manages aggregation rules for sharing aggregated logs and metrics to the Governance Authority</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-24474/L2-SIMPL-24475/Epic-SIMPL-24854/README.md">SIMPL-24854</a> <b>Epic</b> · A Participant creates aggregation rules for sharing aggregated logs and metrics to the Governance Authority</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-24474/L2-SIMPL-24475/Epic-SIMPL-24854/Story-SIMPL-27012/README.md">SIMPL-27012</a> <b>User story</b> · A Participant creates aggregation rules for sharing aggregated logs and metrics to the Governance Authority · <i>In development</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-24474/L2-SIMPL-24475/Epic-SIMPL-24855/README.md">SIMPL-24855</a> <b>Epic</b> · A Participant updates aggregation rules for sharing aggregated logs and metrics to the Governance Authority</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-24474/L2-SIMPL-24475/Epic-SIMPL-24855/Story-SIMPL-29422/README.md">SIMPL-29422</a> <b>User story</b> · A Participant updates aggregation rules · <i>In development</i></div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-24474/L2-SIMPL-24476/README.md">SIMPL-24476</a> <b>L2</b> · A Participant provides audit data to the Governance Authority through their Simpl-Open agent</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-24474/L2-SIMPL-24476/Epic-SIMPL-24856/README.md">SIMPL-24856</a> <b>Epic</b> · A Participant provides audit data to the Governance Authority through their Simpl-Open agent</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-24474/L2-SIMPL-24476/Epic-SIMPL-24856/Story-SIMPL-29423/README.md">SIMPL-29423</a> <b>User story</b> · A Participant provides audit data to the Governance Authority · <i>Planned</i></div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-24474/L2-SIMPL-28888/README.md">SIMPL-28888</a> <b>L2</b> · A Participant manages aggregation rules for sharing aggregated usage contract data to the Governance Authority</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-24474/L2-SIMPL-28888/Epic-SIMPL-28889/README.md">SIMPL-28889</a> <b>Epic</b> · A Participant manage aggregation rules for sharing aggregated usage contract data to the Governance Authority</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-24474/L2-SIMPL-28888/Epic-SIMPL-28889/Story-SIMPL-34634/README.md">SIMPL-34634</a> <b>User story</b> · A Participant collects the aggregated usage contract data from the audit rules · <i>Planned</i></div>
</blockquote>
</details>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-24477/README.md">SIMPL-24477</a> <b>L1</b> · The Governance Authority persists audit data from Participants</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-24477/L2-SIMPL-24483/README.md">SIMPL-24483</a> <b>L2</b> · The Governance Authority persists audit data</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-24477/L2-SIMPL-24483/Epic-SIMPL-24858/README.md">SIMPL-24858</a> <b>Epic</b> · The Governance Authority persists the audit data</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-24477/L2-SIMPL-24483/Epic-SIMPL-24858/Story-SIMPL-29436/README.md">SIMPL-29436</a> <b>User story</b> · The Governance Authority persists aggregated audit data received from Participant · <i>Planned</i></div>
</blockquote>
</details>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-24479/README.md">SIMPL-24479</a> <b>L1</b> · The Governance Authority audits the actions of Participants related to audit rules</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-24479/L2-SIMPL-24480/README.md">SIMPL-24480</a> <b>L2</b> · The Governance Authority creates and configures custom dashboards for standard auditing</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-24479/L2-SIMPL-24480/Epic-SIMPL-24860/README.md">SIMPL-24860</a> <b>Epic</b> · The Governance Authority creates and configures custom dashboards for standard auditing</div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-24479/L2-SIMPL-24480/Epic-SIMPL-24865/README.md">SIMPL-24865</a> <b>Epic</b> · The Governance Authority uses custom dashboards for standard auditing</div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-24479/L2-SIMPL-24481/README.md">SIMPL-24481</a> <b>L2</b> · The Governance Authority creates and configures custom dashboards for ad-hoc auditing</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-24479/L2-SIMPL-24481/Epic-SIMPL-24874/README.md">SIMPL-24874</a> <b>Epic</b> · The Governance Authority creates and configures custom dashboards for ad-hoc auditing</div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-24479/L2-SIMPL-24481/Epic-SIMPL-24876/README.md">SIMPL-24876</a> <b>Epic</b> · The Governance Authority uses custom dashboards for ad-hoc auditing</div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-24482/README.md">SIMPL-24482</a> <b>L1</b> · The Governance Authority generates audit alerts about the actions of Participants related to audit rules</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-24482/L2-SIMPL-24484/README.md">SIMPL-24484</a> <b>L2</b> · The Governance Authority creates and configures audit alerts for standard audits</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-24482/L2-SIMPL-24484/Epic-SIMPL-24873/README.md">SIMPL-24873</a> <b>Epic</b> · The Governance Authority creates and configures audit alerts for standard audits</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-24482/L2-SIMPL-24484/Epic-SIMPL-24873/Story-SIMPL-29882/README.md">SIMPL-29882</a> <b>User story</b> · The Governance Authority creates and configures audit alerts for standard audits · <i>In development</i></div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-24482/L2-SIMPL-24485/README.md">SIMPL-24485</a> <b>L2</b> · The Governance Authority creates and configures audit alerts for ad-hoc audits</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-24482/L2-SIMPL-24485/Epic-SIMPL-24870/README.md">SIMPL-24870</a> <b>Epic</b> · The Governance Authority creates and configures audit alerts for ad-hoc audits</div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-24482/L2-SIMPL-24486/README.md">SIMPL-24486</a> <b>L2</b> ·  The Governance Authority stores audit alerts</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-24482/L2-SIMPL-24486/Epic-SIMPL-24869/README.md">SIMPL-24869</a> <b>Epic</b> · The Governance Authority stores audit alerts</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-24482/L2-SIMPL-24486/Epic-SIMPL-24869/Story-SIMPL-29542/README.md">SIMPL-29542</a> <b>User story</b> · The Governance Authority stores a generated audit alert · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-24482/L2-SIMPL-24487/README.md">SIMPL-24487</a> <b>L2</b> · The Governance Authority generates and sends audit alerts </summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-24482/L2-SIMPL-24487/Epic-SIMPL-24868/README.md">SIMPL-24868</a> <b>Epic</b> · The Governance Authority generates and sends audit alerts </summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-24482/L2-SIMPL-24487/Epic-SIMPL-24868/Story-SIMPL-33264/README.md">SIMPL-33264</a> <b>User story</b> · The Governance Authority generates and sends audit alerts · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-24488/README.md">SIMPL-24488</a> <b>L1</b> · The Governance Authority creates audit reports about the actions of Participants related to audit rules</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-24488/L2-SIMPL-24489/README.md">SIMPL-24489</a> <b>L2</b> · The Governance Authority creates audit reports for standard auditing</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-24488/L2-SIMPL-24489/Epic-SIMPL-24866/README.md">SIMPL-24866</a> <b>Epic</b> · The Governance Authority creates audit reports for standard auditing</div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-24488/L2-SIMPL-24490/README.md">SIMPL-24490</a> <b>L2</b> · The Governance Authority creates audit reports for ad-hoc auditing</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-24488/L2-SIMPL-24490/Epic-SIMPL-24867/README.md">SIMPL-24867</a> <b>Epic</b> · The Governance Authority creates audit reports for ad-hoc auditing</div>
</blockquote>
</details>
</blockquote>
</details>
</blockquote>
</details>

---

_Generated by `tools/build-requirements/build.py` from the foundations repositories `requirements` and `business-processes`. Manual changes here will be overwritten._
