> **Simpl-Open requirements.** [Requirements index](../README.md) · [PBI Browser](../pbi-browser.md#pbi-browser) · [Traceability Tree](../pbi-browser.md#traceability-tree)

<!--
key: SIMPL-22696
type: L0 Requirement
summary: SA06 - Governance Authority manages metadata quality rules
status: In Progress
priority: Low
published: "Yes"
requirement_type: [Functional]
requirement_version: "1.0"
children: [SIMPL-24082, SIMPL-24083, SIMPL-24084, SIMPL-24085, SIMPL-24086, SIMPL-24087, SIMPL-24088, SIMPL-24089, SIMPL-24090, SIMPL-24091]
created: 2026-01-05
updated: 2026-12-06
-->

# SA06 - Governance Authority manages metadata quality rules

> **Trace:** [Requirements](../README.md) › SA06 · SIMPL-22696 (L0)
>
> **L0 Requirement** · PUBLISHED IN WEB SITE: **Yes** · Requirement Type: **Functional**
>
> **See also:** [Business process description](business-process.md)

<!-- field: description -->
## Description

SA06 - Governance Authority manages metadata quality rules - SIMPL - Confluence

---

<!-- field: linked_page -->
## SA06 - Governance Authority manages metadata quality rules

##### Overview

This supporting activity covers the management of metadata quality rules and related governance rules, which supports the management of resource descriptions (BP05B). When a Provider creates or updates resource descriptions, they will receive insights in the quality of the metadata they provided and only high quality resource descriptions are accepted for publication. Upon the search of resources (BP06), Consumers are supported by receiving insights in the quality of the metadata of the found resources and by giving them the opportunity to filter search results based on quality scores.

Core concepts metadata quality management:

- Metadata quality rules are defined based on the values of the properties of a resource description and the outcome is a **quality score;**
- Metadata quality rules are linked to **metadata quality dimensions** (e.g. Accuracy, completeness, timeliness, availability) ;
- Each metadata quality dimension can consist of multiple metadata quality rules. The metadata quality rules are **combined** with a weighted sum to determine the **dimension quality score;**
- The **metadata quality overall score** is determined by combining the metadata quality dimension scores using a weighted sum;
- The _Governance Authority_ can define a **metadata quality classification** (e.g. Poor, Medium, Good) to label the level of quality for a specific **metadata quality dimension;**
- The metadata quality classification is determined based on **quality score ranges** (e.g. Poor: 0-40%, Medium: 40-60%, Good: 60-100%). The _Governance Authority_ can configure the **score ranges per metadata quality classification;**
- The _Governance Authority_ can define a **metadata quality threshold** for each metadata quality dimension. If the dimension quality score is lower than the metadata quality threshold, the publication of the resource description is **rejected**.

![Untitled Diagram](media/SA06__Untitled-Diagram.png){width=561}

Simpl-Open supports the _Governance Authority_ in the management of metadata quality rules by allowing them to:

- Create, update or delete metadata quality rules.
- Create, update, or delete metadata quality governance rules such as quality dimensions, quality calculation weights, quality score ranges, and quality thresholds.

Simpl-Open supports all _Participants_ in their understanding of the metadata quality scores by allowing them to:

- Consult the available metadata quality rules and and related governance rules.

- Notifying them in the event of changes to the metadata quality rules and related governance rules.

##### Actors

The following actors are involved:

- _Governance Authority_: Management of metadata quality rules and related governance rules;

- _All Participants_: Consultation of metadata quality rules and related governance rules and notifications about changes of those rules.

##### Assumptions

None.

##### Prerequisites

- **Data space is configured:** The _Governance Authority_ has configured the data space catalogue with the corresponding vocabulary and schemas to have the general structure of a resource description, contract clauses, and other vital components (Business Process 2).

##### Details

The following shows the detailed business process diagram and gives the step descriptions:

![image-2026-1-19_12-37-2](media/SA06__image-2026-1-19_12-37-2.png)

**Trigger metadata quality management**

The _Governance Authority_ consults their current metadata quality rules and related governance rules and decides whether to create a new metadata quality or metadata quality governance rule, to update an existing metadata quality or metadata quality governance rule, or to delete an existing rule. This initiates the management of metadata quality.

**Manage metadata quality rules**

**SA06.01 Create a metadata quality rule**

The _Governance Authority_ creates a new metadata quality rule by:

- Defining the logic that determines the quality score based on the evaluation of the values of the properties from the resource description (e.g. the quality score for the dimension completeness is determined by evaluating the amount of optional properties that the Provider has submitted);
- Linking the metadata quality rule to a metadata quality dimension;
- Adding a quality calculation weight for calculating the dimension quality score.

**SA06.02 Update a metadata quality rule**

The _Governance Authority_ updates a selected metadata quality rule by updating:

- The logic that determines the quality score;
- The link to the metadata quality dimension;
- The quality calculation weight for calculating the dimension quality score.

**SA06.03 Delete a metadata quality rule**

The _Governance Authority_ deletes a selected metadata quality rule.

**Manage metadata quality governance rules**

**SA06.04 Create a metadata quality governance rule**

The _Governance Authority_ creates a new metadata quality governance rule:

- Create a new metadata quality dimension, including the quality calculation weight for calculating the metadata quality overall score;

- Create a new metadata quality classification for the metadata quality overall score;
- Create a new metadata quality classification for a specific quality dimension;
- Create a new quality score range for the metadata quality overall score;
- Create a new quality score range for a specific quality classification;
- Create a new metadata quality threshold.

**SA06.05 Update a metadata quality governance rule**

The _Governance Authority_ updates a selected metadata quality governance rule.

**SA06.06 Delete a metadata quality governance rule**

The _Governance Authority_ deletes a selected metadata quality governance rule.

**Overarching**

**SA06.07 Calculate and store the metadata quality scores and classifications**

The _Governance Authority_ calculates and stores the following metadata quality scores and classifications when the underlying metadata quality rules or metadata quality governance rules are changed.

- The metadata quality score for each dimension;
- The metadata quality classification for each dimension;
- The metadata quality overall score;
- The metadata quality classification for the metadata quality overall score.

**SA06.08 Notify all Participants about changes to metadata quality and metadata quality governance rules**

The _Governance Authority_ notifies all _Participants_ about changes to metadata quality and metadata quality governance rules so that they can check the updated quality scores of the resources they published or consumed.

**Outcomes**

- **Metadata quality rules defined, updated, or deleted:** The _Governance Authority_ has created, updated, or deleted metadata quality rules, and _Participants_ have been notified.

- **Metadata quality governance rules defined, updated, or deleted:** The _Governance Authority_ has created, updated, or deleted metadata quality governance rules, and _Participants_ have been notified.

---

<!-- field: relations -->
## Relations

**Children**

- 🔗 [SIMPL-24082 - A Participant consults metadata quality information](L1-SIMPL-24082/README.md) (L1 Requirement)
- 🔗 [SIMPL-24083 - A Participant consults metadata quality scores](L1-SIMPL-24083/README.md) (L1 Requirement)
- 🔗 [SIMPL-24084 - The Governance Authority creates a metadata quality rule](L1-SIMPL-24084/README.md) (L1 Requirement)
- 🔗 [SIMPL-24085 - The Governance Authority updates a metadata quality rule](L1-SIMPL-24085/README.md) (L1 Requirement)
- 🔗 [SIMPL-24086 - The Governance Authority deletes a metadata quality rule](L1-SIMPL-24086/README.md) (L1 Requirement)
- 🔗 [SIMPL-24087 - The Governance Authority creates a metadata quality governance rule](L1-SIMPL-24087/README.md) (L1 Requirement)
- 🔗 [SIMPL-24088 - The Governance Authority updates a metadata quality governance rule](L1-SIMPL-24088/README.md) (L1 Requirement)
- 🔗 [SIMPL-24089 - The Governance Authority deletes a metadata quality governance rule](L1-SIMPL-24089/README.md) (L1 Requirement)
- 🔗 [SIMPL-24090 - The Governance Authority calculates and stores the metadata quality scores and classifications](L1-SIMPL-24090/README.md) (L1 Requirement)
- 🔗 [SIMPL-24091 - The Governance Authority notifies all Participants about changes to metadata quality and governance rules](L1-SIMPL-24091/README.md) (L1 Requirement)

## What this folder holds

This page is the L0 item SIMPL-22696, which stands for the business process. Under it are 10 high-level requirements (L1), each with its detailed requirements (L2), the Epics that deliver them and the user stories that build them. In total **50 items:** 1 L0, 10 L1, 12 L2, 10 Epic, 17 User story.

| L1 | High-level requirement | Items under it |
| --- | --- | --- |
| [SIMPL-24082](L1-SIMPL-24082/README.md) | A Participant consults metadata quality information | 7 |
| [SIMPL-24083](L1-SIMPL-24083/README.md) | A Participant consults metadata quality scores | 8 |
| [SIMPL-24084](L1-SIMPL-24084/README.md) | The Governance Authority creates a metadata quality rule | 5 |
| [SIMPL-24085](L1-SIMPL-24085/README.md) | The Governance Authority updates a metadata quality rule | 1 |
| [SIMPL-24086](L1-SIMPL-24086/README.md) | The Governance Authority deletes a metadata quality rule | 1 |
| [SIMPL-24087](L1-SIMPL-24087/README.md) | The Governance Authority creates a metadata quality governance rule | 4 |
| [SIMPL-24088](L1-SIMPL-24088/README.md) | The Governance Authority updates a metadata quality governance rule | 4 |
| [SIMPL-24089](L1-SIMPL-24089/README.md) | The Governance Authority deletes a metadata quality governance rule | 3 |
| [SIMPL-24090](L1-SIMPL-24090/README.md) | The Governance Authority calculates and stores the metadata quality scores and classifications | 3 |
| [SIMPL-24091](L1-SIMPL-24091/README.md) | The Governance Authority notifies all Participants about changes to metadata quality and governance rules | 3 |

## Tree

Every item, with its level and title. Expand an item to see what is under it. User stories also show how far their development is: Planned, In development or Developed.

<details open>
<summary><a href="README.md">SIMPL-22696</a> <b>L0</b> · SA06 - Governance Authority manages metadata quality rules</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-24082/README.md">SIMPL-24082</a> <b>L1</b> · A Participant consults metadata quality information</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-24082/L2-SIMPL-24092/README.md">SIMPL-24092</a> <b>L2</b> · A Participant consults the metadata quality rules</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-24082/L2-SIMPL-24092/Epic-SIMPL-24109/README.md">SIMPL-24109</a> <b>Epic</b> · A Participant consults the metadata quality rules via the UI and API</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-24082/L2-SIMPL-24092/Epic-SIMPL-24109/Story-SIMPL-27789/README.md">SIMPL-27789</a> <b>User story</b> · [UI] Participant consult metadata quality rules from Metadata Quality Profile · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-24082/L2-SIMPL-24092/Epic-SIMPL-24109/Story-SIMPL-28699/README.md">SIMPL-28699</a> <b>User story</b> · [API] - API to retrieve Metadata Quality Profile · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-24082/L2-SIMPL-24093/README.md">SIMPL-24093</a> <b>L2</b> · A Participant consults the metadata quality governance rules</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-24082/L2-SIMPL-24093/Epic-SIMPL-24110/README.md">SIMPL-24110</a> <b>Epic</b> · A Participant consults the metadata quality governance rules via the UI and API</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-24082/L2-SIMPL-24093/Epic-SIMPL-24110/Story-SIMPL-27794/README.md">SIMPL-27794</a> <b>User story</b> · [UI] Participant consult metadata quality governance rules from Metadata Quality Profile · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-24083/README.md">SIMPL-24083</a> <b>L1</b> · A Participant consults metadata quality scores</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-24083/L2-SIMPL-24094/README.md">SIMPL-24094</a> <b>L2</b> · A Participant consults the metadata quality scores of the resources they are associated with</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-24083/L2-SIMPL-24094/Epic-SIMPL-24111/README.md">SIMPL-24111</a> <b>Epic</b> · A Participant consults the overall metadata quality scores for a specific resource description via UI and API</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-24083/L2-SIMPL-24094/Epic-SIMPL-24111/Story-SIMPL-28441/README.md">SIMPL-28441</a> <b>User story</b> · [UI] Participant consult overall metadata quality score and categorization in search overview · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-24083/L2-SIMPL-24095/README.md">SIMPL-24095</a> <b>L2</b> · A Participant consults the details of the metadata quality scores of the resources they are associated with</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-24083/L2-SIMPL-24095/Epic-SIMPL-24112/README.md">SIMPL-24112</a> <b>Epic</b> · A Provider consults detailed metadata quality scores for a specific resource description via the UI and API</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-24083/L2-SIMPL-24095/Epic-SIMPL-24112/Story-SIMPL-28426/README.md">SIMPL-28426</a> <b>User story</b> · [UI] Provider consult detailed metadata quality scores and full QAR for a specific resource description · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-24083/L2-SIMPL-24095/Epic-SIMPL-24112/Story-SIMPL-30586/README.md">SIMPL-30586</a> <b>User story</b> · [BE] [API Implementation] Retrieve Quality Assessment Record for Self-Description (XFSC-Catalogue) · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-24083/L2-SIMPL-24095/Epic-SIMPL-24112/Story-SIMPL-30597/README.md">SIMPL-30597</a> <b>User story</b> · [BE] [API Implementation] Retrieve Quality Assessment Record for Self-Description (xfsc-adv-search) · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-24084/README.md">SIMPL-24084</a> <b>L1</b> · The Governance Authority creates a metadata quality rule</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-24084/L2-SIMPL-24096/README.md">SIMPL-24096</a> <b>L2</b> · The Governance Authority defines the logic of a new metadata quality rule</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-24084/L2-SIMPL-24096/Epic-SIMPL-24113/README.md">SIMPL-24113</a> <b>Epic</b> · The Governance Authority defines the logic of a new metadata quality rule via the UI and API</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-24084/L2-SIMPL-24096/Epic-SIMPL-24113/Story-SIMPL-27611/README.md">SIMPL-27611</a> <b>User story</b> · [UI] Governance Authority create and manage metadata quality rules as dqv:Metric · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-24084/L2-SIMPL-24096/Epic-SIMPL-24113/Story-SIMPL-28654/README.md">SIMPL-28654</a> <b>User story</b> · [API] Governance Authority create and manage metadata quality rules as dqv:Metric · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-24084/L2-SIMPL-24096/Epic-SIMPL-24113/Story-SIMPL-33712/README.md">SIMPL-33712</a> <b>User story</b> · [UI] Governance Authority displays the Metadata Quality Profiles · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-24085/README.md">SIMPL-24085</a> <b>L1</b> · The Governance Authority updates a metadata quality rule</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-24085/L2-SIMPL-24097/README.md">SIMPL-24097</a> <b>L2</b> · The Governance Authority updates the logic of a selected metadata quality rule</div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-24086/README.md">SIMPL-24086</a> <b>L1</b> · The Governance Authority deletes a metadata quality rule</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-24086/L2-SIMPL-24098/README.md">SIMPL-24098</a> <b>L2</b> · The Governance Authority deletes a selected metadata quality rule</div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-24087/README.md">SIMPL-24087</a> <b>L1</b> · The Governance Authority creates a metadata quality governance rule</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-24087/L2-SIMPL-24099/README.md">SIMPL-24099</a> <b>L2</b> · The Governance Authority creates a metadata quality governance rule</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-24087/L2-SIMPL-24099/Epic-SIMPL-24116/README.md">SIMPL-24116</a> <b>Epic</b> · The Governance Authority creates a metadata quality governance rule via the UI and API</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-24087/L2-SIMPL-24099/Epic-SIMPL-24116/Story-SIMPL-27608/README.md">SIMPL-27608</a> <b>User story</b> · [API] Governance Authority create and manage Metadata Quality Governance Rules · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-24087/L2-SIMPL-24099/Epic-SIMPL-24116/Story-SIMPL-28648/README.md">SIMPL-28648</a> <b>User story</b> · [UI] Governance Authority create and manage Metadata Quality Governance Rules · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-24088/README.md">SIMPL-24088</a> <b>L1</b> · The Governance Authority updates a metadata quality governance rule</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-24088/L2-SIMPL-24100/README.md">SIMPL-24100</a> <b>L2</b> · The Governance Authority updates a selected metadata quality governance rule</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-24088/L2-SIMPL-24100/Epic-SIMPL-24117/README.md">SIMPL-24117</a> <b>Epic</b> · The Governance Authority updates a selected metadata quality governance rule via the UI and API</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-24088/L2-SIMPL-24100/Epic-SIMPL-24117/Story-SIMPL-28144/README.md">SIMPL-28144</a> <b>User story</b> · [UI] Governance Authority update metadata quality governance rules by publishing an updated Metadata Quality Profile · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-24088/L2-SIMPL-24100/Epic-SIMPL-24117/Story-SIMPL-28680/README.md">SIMPL-28680</a> <b>User story</b> · [API] Governance Authority update metadata quality governance rules by publishing an updated Metadata Quality Profile · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-24089/README.md">SIMPL-24089</a> <b>L1</b> · The Governance Authority deletes a metadata quality governance rule</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-24089/L2-SIMPL-24101/README.md">SIMPL-24101</a> <b>L2</b> · The Governance Authority deletes a selected metadata quality governance rule</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-24089/L2-SIMPL-24101/Epic-SIMPL-24118/README.md">SIMPL-24118</a> <b>Epic</b> · The Governance Authority deletes a selected metadata quality governance rule via the UI and API</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-24089/L2-SIMPL-24101/Epic-SIMPL-24118/Story-SIMPL-28145/README.md">SIMPL-28145</a> <b>User story</b> · [API Implementation] Governance Authority delete a complete Metadata Quality Profile · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-24090/README.md">SIMPL-24090</a> <b>L1</b> · The Governance Authority calculates and stores the metadata quality scores and classifications</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-24090/L2-SIMPL-24103/README.md">SIMPL-24103</a> <b>L2</b> · The Governance Authority calculates and stores the metadata quality scores and classifications when the underlying metadata quality rules are changed</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-24090/L2-SIMPL-24103/Epic-SIMPL-24119/README.md">SIMPL-24119</a> <b>Epic</b> · The Governance Authority recalculates and stores metadata quality scores and classifications after rule changes</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-24090/L2-SIMPL-24103/Epic-SIMPL-24119/Story-SIMPL-28410/README.md">SIMPL-28410</a> <b>User story</b> · Governance Authority trigger asynchronous recalculation after new profile version activation · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-24091/README.md">SIMPL-24091</a> <b>L1</b> · The Governance Authority notifies all Participants about changes to metadata quality and governance rules</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-24091/L2-SIMPL-24104/README.md">SIMPL-24104</a> <b>L2</b> · The Governance Authority notifies all Participants about changes to metadata quality and governance rules</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-24091/L2-SIMPL-24104/Epic-SIMPL-24120/README.md">SIMPL-24120</a> <b>Epic</b> · The Governance Authority notifies all Participants about detailed metadata quality and governance changes</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-24091/L2-SIMPL-24104/Epic-SIMPL-24120/Story-SIMPL-28147/README.md">SIMPL-28147</a> <b>User story</b> · Governance Authority notify all Participants about effective metadata quality and governance profile changes via Notification Service · <i>Developed</i></div>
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
