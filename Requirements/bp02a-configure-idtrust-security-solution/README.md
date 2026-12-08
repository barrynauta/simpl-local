> **Simpl-Open requirements.** [Requirements index](../README.md) · [PBI Browser](../pbi-browser.md#pbi-browser) · [Traceability Tree](../pbi-browser.md#traceability-tree)

<!--
key: SIMPL-18783
type: L0 Requirement
summary: BP02A - Configure ID/Trust security solution
status: In Progress
priority: Low
published: "Yes"
requirement_type: [Functional]
requirement_version: "1.0"
children: [SIMPL-10171, SIMPL-10192, SIMPL-31409]
created: 2025-09-29
updated: 2026-12-06
-->

# BP02A - Configure ID/Trust security solution

> **Trace:** [Requirements](../README.md) › BP02A · SIMPL-18783 (L0)
>
> **L0 Requirement** · PUBLISHED IN WEB SITE: **Yes** · Requirement Type: **Functional**
>
> **See also:** [Business process description](business-process.md)

<!-- field: description -->
## Description

Link BP02A: BP02A - Configure ID/Trust security solution - SIMPL - Confluence

---

<!-- field: linked_page -->
## BP02A - Configure ID/Trust security solution

##### Summary of changes

| | | |
| --- | --- | --- |
| C1 | Add new step BP02A.04 | Add step BP02A.04 Configure onboarding registration policies |

##### Overview

This set-up of the identification and trust in the _Governance Authority_ details the tasks required to configure the _Governance Authority_ agent to secure communication between _Participants_. The process involves the initial configuration and management of the identity attributes that secure the ABAC communication, the definition and management of onboarding procedure templates along with their validation rules and the customisation of technical aspects of the secure communication between _Participants_.

![R36 BP02A - Configure ID Trust security solution - HL View](media/BP02A__R36-BP02A-Configure-ID-Trust-security-solution-HL-View.jpg)

##### Actors

The following actor is involved:

- _Governance Authority_

##### Assumptions

The following assumptions are made:

- The _Governance Authority_ has installed the Simpl-Open agent and default identity attributes

##### Prerequisites

The following prerequisites must be fulfilled:

- **Governance Authority configured and ready for operations:** The _Governance Authority_ has installed the Simpl-Open agent and default identity attributes (Parent Business Process 2).
- **End-User authenticated & authorised:** The _Governance Authority Representative_ is authenticated and has the appropriate role and permissions to perform the steps in the process (Business Process 03B).

##### Details

The following shows the detailed business process diagram and gives the step descriptions.

![BP02A - Configure ID Trust security solution - Detailed View](media/BP02A__Configure-ID-Trust-security-solution-Detailed-View.jpg)

**Trigger ID/Trust configuration**

The Governance Authority initiates the process to configure the identity and trust solution in the _Governance Authority_ agent.

**BP02A.01 Configure data space identity attributes**

The _Governance Authority_ representative configures new custom identity attributes, additional to the built-in/predefined identity attributes.

**BP02A.02 Configure onboarding procedure templates**

The _Governance Authority_ representative configures onboarding procedure templates for each _Participant_ type, along with documents, expiration timeframes and validation rules.

**BP02A.03 Configure the data space security settings**

The _Governance Authority_ representative configures the security settings of the data space (e.g. encryption methods, token expiration policies)

**BP02A.04 Configure onboarding registration policies**

The _Governance Authority_ representative sets up the rules for new applicants during registration, such as the Terms and Conditions and password requirements.

**Outcomes**

- **Onboarding procedure templates and policies configured:** The _Governance Authority_ set-up is completed and the _Governance Authority_ is ready to onboard new _Participants_.
- **Data space security settings configured:** _Participants_ can communicate between each other in a secure way.

---

<!-- field: relations -->
## Relations

**Children**

- 🔗 [SIMPL-10171 - Configure Onboarding Procedure Templates](L1-SIMPL-10171/README.md) (L1 Requirement)
- 🔗 [SIMPL-10192 - Configure Dataspace Identity Attributes](L1-SIMPL-10192/README.md) (L1 Requirement)
- 🔗 [SIMPL-31409 - Governance Authority configures onboarding terms and conditions](L1-SIMPL-31409/README.md) (L1 Requirement)

## What this folder holds

This page is the L0 item SIMPL-18783, which stands for the business process. Under it are 3 high-level requirements (L1), each with its detailed requirements (L2), the Epics that deliver them and the user stories that build them. In total **65 items:** 1 L0, 3 L1, 6 L2, 12 Epic, 43 User story.

| L1 | High-level requirement | Items under it |
| --- | --- | --- |
| [SIMPL-10171](L1-SIMPL-10171/README.md) | Configure Onboarding Procedure Templates | 44 |
| [SIMPL-10192](L1-SIMPL-10192/README.md) | Configure Dataspace Identity Attributes | 14 |
| [SIMPL-31409](L1-SIMPL-31409/README.md) | Governance Authority configures onboarding terms and conditions | 3 |

## Tree

Every item, with its level and title. Expand an item to see what is under it. User stories also show how far their development is: Planned, In development or Developed.

<details open>
<summary><a href="README.md">SIMPL-18783</a> <b>L0</b> · BP02A - Configure ID/Trust security solution</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-10171/README.md">SIMPL-10171</a> <b>L1</b> · Configure Onboarding Procedure Templates</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-10171/L2-SIMPL-3995/README.md">SIMPL-3995</a> <b>L2</b> · Define the onboarding process documentation</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-10171/L2-SIMPL-3995/Epic-SIMPL-2175/README.md">SIMPL-2175</a> <b>Epic</b> · Onboarding Process Governance Framework - resources/documents</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-10171/L2-SIMPL-3995/Epic-SIMPL-2175/Story-SIMPL-246/README.md">SIMPL-246</a> <b>User story</b> · [UI] Onboarding administration dashboard - access granted · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-10171/L2-SIMPL-3995/Epic-SIMPL-2175/Story-SIMPL-255/README.md">SIMPL-255</a> <b>User story</b> · [UI] Onboarding administration dashboard - access denied · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-10171/L2-SIMPL-3995/Epic-SIMPL-2175/Story-SIMPL-4746/README.md">SIMPL-4746</a> <b>User story</b> · [UI] Dataspace Governance Authority onboarding procedure templates summary page · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-10171/L2-SIMPL-3995/Epic-SIMPL-2175/Story-SIMPL-4747/README.md">SIMPL-4747</a> <b>User story</b> · [UI] Dataspace Governance Authority creates an onboarding procedure template for a given partipant type · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-10171/L2-SIMPL-3995/Epic-SIMPL-2175/Story-SIMPL-5114/README.md">SIMPL-5114</a> <b>User story</b> · [API] Management API for Onboarding procedure template · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-10171/L2-SIMPL-3995/Epic-SIMPL-2175/Story-SIMPL-5115/README.md">SIMPL-5115</a> <b>User story</b> · [API] Management API for mime types · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-10171/L2-SIMPL-3995/Epic-SIMPL-2175/Story-SIMPL-8410/README.md">SIMPL-8410</a> <b>User story</b> · [API] Add the &quot;name&quot; attribute to document templates · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-10171/L2-SIMPL-3995/Epic-SIMPL-2175/Story-SIMPL-8887/README.md">SIMPL-8887</a> <b>User story</b> · [UI] Add the &quot;name&quot; attribute to document templates · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-10171/L2-SIMPL-3995/Epic-SIMPL-2175/Story-SIMPL-18234/README.md">SIMPL-18234</a> <b>User story</b> · [UI] [IMPROVEMENT] Governance Authority fills application instructions on an onboarding procedure template · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-10171/L2-SIMPL-3995/Epic-SIMPL-2175/Story-SIMPL-18235/README.md">SIMPL-18235</a> <b>User story</b> · [API] [IMPROVEMENT] Governance Authority fills application instructions on an onboarding procedure template · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-10171/L2-SIMPL-3995/Epic-SIMPL-2175/Story-SIMPL-20517/README.md">SIMPL-20517</a> <b>User story</b> · [UI][IMPROVEMENT] Governance Authority Manages document template types on onboarding procedure templates · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-10171/L2-SIMPL-3995/Epic-SIMPL-2175/Story-SIMPL-20532/README.md">SIMPL-20532</a> <b>User story</b> · [API][IMPROVEMENT] Governance Authority Manages different document template types on onboarding procedure templates · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-10171/L2-SIMPL-3995/Epic-SIMPL-2175/Story-SIMPL-22405/README.md">SIMPL-22405</a> <b>User story</b> · [API][IMPROVEMENT] Dataspace Governance Authority updates onboarding expirationTimeframe and credentialId · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-10171/L2-SIMPL-10173/README.md">SIMPL-10173</a> <b>L2</b> · Configure a ruleset for the automatic validation of onboarding request documents</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-10171/L2-SIMPL-10173/Epic-SIMPL-8337/README.md">SIMPL-8337</a> <b>Epic</b> · Governance authority creates content check rules for automated document validation</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-10171/L2-SIMPL-10173/Epic-SIMPL-8337/Story-SIMPL-6364/README.md">SIMPL-6364</a> <b>User story</b> · [API] Governance Authority manages content check validation rules on onboarding procedure template · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-10171/L2-SIMPL-10173/Epic-SIMPL-8337/Story-SIMPL-7923/README.md">SIMPL-7923</a> <b>User story</b> · [UI] Governance Authority manages content check validation rules on onboarding procedure template · <i>Developed</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-10171/L2-SIMPL-10173/Epic-SIMPL-10507/README.md">SIMPL-10507</a> <b>Epic</b> · Governance authority creates presence check rules to check if a document is uploaded</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-10171/L2-SIMPL-10173/Epic-SIMPL-10507/Story-SIMPL-10510/README.md">SIMPL-10510</a> <b>User story</b> · [API] Governance Authority manages presence check validation rules on onboarding procedure template · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-10171/L2-SIMPL-10173/Epic-SIMPL-10507/Story-SIMPL-10511/README.md">SIMPL-10511</a> <b>User story</b> · [UI] Governance Authority manages presence check validation rules on onboarding procedure template · <i>Developed</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-10171/L2-SIMPL-10173/Epic-SIMPL-10508/README.md">SIMPL-10508</a> <b>Epic</b> · Governance Authority creates composite rules with custom logical conditions for document validation</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-10171/L2-SIMPL-10173/Epic-SIMPL-10508/Story-SIMPL-8499/README.md">SIMPL-8499</a> <b>User story</b> · [API] Governance Authority manages composite validation rules on onboarding procedure template · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-10171/L2-SIMPL-10173/Epic-SIMPL-10508/Story-SIMPL-8500/README.md">SIMPL-8500</a> <b>User story</b> · [UI] Governance Authority manages composite validation rules on onboarding procedure template · <i>Developed</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-10171/L2-SIMPL-10173/Epic-SIMPL-12326/README.md">SIMPL-12326</a> <b>Epic</b> · Governance authority deletes a validation rule</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-10171/L2-SIMPL-10173/Epic-SIMPL-12326/Story-SIMPL-11766/README.md">SIMPL-11766</a> <b>User story</b> · [UI] Governance Authority deletes a validation rule · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-10171/L2-SIMPL-10173/Epic-SIMPL-12326/Story-SIMPL-11767/README.md">SIMPL-11767</a> <b>User story</b> · [API] Governance Authority deletes a validation rule · <i>Developed</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-10171/L2-SIMPL-10173/Epic-SIMPL-19153/README.md">SIMPL-19153</a> <b>Epic</b> · Governance authority creates eIDAS rules for automated onboarding request validation</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-10171/L2-SIMPL-10173/Epic-SIMPL-19153/Story-SIMPL-20250/README.md">SIMPL-20250</a> <b>User story</b> · [UI] Governance Authority creates and updates eIDAS rules on onboarding procedure templates · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-10171/L2-SIMPL-10173/Epic-SIMPL-19153/Story-SIMPL-20251/README.md">SIMPL-20251</a> <b>User story</b> · [API] Governance Authority manages eIDAS rules on onboarding procedure templates · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-10171/L2-SIMPL-10173/Epic-SIMPL-19153/Story-SIMPL-20516/README.md">SIMPL-20516</a> <b>User story</b> · [UI] Governance Authority Manages eIDAS document on onboarding procedure templates · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-10171/L2-SIMPL-10173/Epic-SIMPL-19153/Story-SIMPL-20519/README.md">SIMPL-20519</a> <b>User story</b> · [API] Governance Authority Manages eIDAS document on onboarding procedure templates · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-10171/L2-SIMPL-10173/Epic-SIMPL-19153/Story-SIMPL-20637/README.md">SIMPL-20637</a> <b>User story</b> · [API] Governance Authority retrieves the list of eIDAS attributes · <i>Developed</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-10171/L2-SIMPL-10173/Epic-SIMPL-24264/README.md">SIMPL-24264</a> <b>Epic</b> · Governance authority deletes validation rules used in existing onboarding requests</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-10171/L2-SIMPL-10173/Epic-SIMPL-24264/Story-SIMPL-18911/README.md">SIMPL-18911</a> <b>User story</b> · [UI][IMPROVEMENT] Prevent the deletion of a document template linked to an onboarding validation rule · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-10171/L2-SIMPL-10173/Epic-SIMPL-24264/Story-SIMPL-24176/README.md">SIMPL-24176</a> <b>User story</b> · [API][IMPROVEMENT] Prevent the deletion of a document template linked to an onboarding validation rule · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-10171/L2-SIMPL-10173/Epic-SIMPL-24264/Story-SIMPL-24262/README.md">SIMPL-24262</a> <b>User story</b> · [UI][IMPROVEMENT] Allow the deletion of a validation rule even if used in an existing onboarding request · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-10171/L2-SIMPL-10173/Epic-SIMPL-24264/Story-SIMPL-24263/README.md">SIMPL-24263</a> <b>User story</b> · [API][IMPROVEMENT] Allow the deletion of a validation rule even if used in an existing onboarding request · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-10171/L2-SIMPL-10174/README.md">SIMPL-10174</a> <b>L2</b> · Define identity attributes for an Onboarding Procedure Template</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-10171/L2-SIMPL-10174/Epic-SIMPL-10175/README.md">SIMPL-10175</a> <b>Epic</b> · Dataspace Governance authority links a subset of identity attributes to an onboarding procedure template</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-10171/L2-SIMPL-10174/Epic-SIMPL-10175/Story-SIMPL-7928/README.md">SIMPL-7928</a> <b>User story</b> · [API] Governance Authority selects Security Identity Attributes for an Onboarding Procedure Template · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-10171/L2-SIMPL-10174/Epic-SIMPL-10175/Story-SIMPL-8227/README.md">SIMPL-8227</a> <b>User story</b> · [UI] Governance Authority selects Security Identity Attributes for an Onboarding Procedure Template · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-10171/L2-SIMPL-10174/Epic-SIMPL-10175/Story-SIMPL-18671/README.md">SIMPL-18671</a> <b>User story</b> · [UI] [IMPROVEMENT] Participant detail page - Assign attributes · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-10192/README.md">SIMPL-10192</a> <b>L1</b> · Configure Dataspace Identity Attributes</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-10192/L2-SIMPL-1610/README.md">SIMPL-1610</a> <b>L2</b> · Defining preconfigured attributes</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-10192/L2-SIMPL-1610/Epic-SIMPL-10194/README.md">SIMPL-10194</a> <b>Epic</b> · Setup default identity attributes in the Governance Authority Agent</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-10192/L2-SIMPL-1610/Epic-SIMPL-10194/Story-SIMPL-13919/README.md">SIMPL-13919</a> <b>User story</b> · Governance Authority intialization with built-in identity attributes · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-10192/L2-SIMPL-1610/Epic-SIMPL-10194/Story-SIMPL-13920/README.md">SIMPL-13920</a> <b>User story</b> · [UI] Prevent Governance Authority from updating or creating built-in identity attributes · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-10192/L2-SIMPL-1610/Epic-SIMPL-10194/Story-SIMPL-13998/README.md">SIMPL-13998</a> <b>User story</b> · [API] Prevent Governance Authority from updating or creating built-in identity attributes · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-10192/L2-SIMPL-1612/README.md">SIMPL-1612</a> <b>L2</b> · Tier 2 identity attributes configuration</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-10192/L2-SIMPL-1612/Epic-SIMPL-24949/README.md">SIMPL-24949</a> <b>Epic</b> · Governance Authority marks identity attributes as public</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-10192/L2-SIMPL-1612/Epic-SIMPL-24949/Story-SIMPL-25007/README.md">SIMPL-25007</a> <b>User story</b> · [API] Governance authority manages public identity attributes · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-10192/L2-SIMPL-1612/Epic-SIMPL-24949/Story-SIMPL-25008/README.md">SIMPL-25008</a> <b>User story</b> · [UI] Governance authority manages public identity attributes · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-10192/L2-SIMPL-1612/Epic-SIMPL-24949/Story-SIMPL-25086/README.md">SIMPL-25086</a> <b>User story</b> · Governance Authority to have search and consumption identity attributes marked as public · <i>Developed</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-10192/L2-SIMPL-1612/Epic-SIMPL-24950/README.md">SIMPL-24950</a> <b>Epic</b> · Governance Authority marks identity attributes as federable</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-10192/L2-SIMPL-1612/Epic-SIMPL-24950/Story-SIMPL-25009/README.md">SIMPL-25009</a> <b>User story</b> · [API] Governance authority manages federable identity attributes · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-10192/L2-SIMPL-1612/Epic-SIMPL-24950/Story-SIMPL-25010/README.md">SIMPL-25010</a> <b>User story</b> · [UI] Governance authority manages federable identity attributes · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-10192/L2-SIMPL-1612/Epic-SIMPL-24950/Story-SIMPL-25087/README.md">SIMPL-25087</a> <b>User story</b> · Governance Authority to have search and consumption identity attributes marked as federable · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-31409/README.md">SIMPL-31409</a> <b>L1</b> · Governance Authority configures onboarding terms and conditions</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-31409/L2-SIMPL-31410/README.md">SIMPL-31410</a> <b>L2</b> · Governance Authority configures onboarding terms and conditions</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-31409/L2-SIMPL-31410/Epic-SIMPL-31411/README.md">SIMPL-31411</a> <b>Epic</b> · Governance Authority configures terms and conditions for Applicants</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-31409/L2-SIMPL-31410/Epic-SIMPL-31411/Story-SIMPL-34233/README.md">SIMPL-34233</a> <b>User story</b> · Applicant accepts changed Terms and Conditions · <i>Developed</i></div>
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
