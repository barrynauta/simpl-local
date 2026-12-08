> **Simpl-Open requirements.** [Requirements index](../README.md) · [PBI Browser](../pbi-browser.md#pbi-browser) · [Traceability Tree](../pbi-browser.md#traceability-tree)

<!--
key: SIMPL-10765
type: L0 Requirement
summary: "BP03A – Onboarding of a New Dataspace Participant - Providers (data - application - infrastructure) & Consumers"
status: In Progress
priority: Low
impact_on: Business
published: "Yes"
requirement_type: [Functional]
requirement_version: "2.0"
children: [SIMPL-1286, SIMPL-1287, SIMPL-1288, SIMPL-1291]
created: 2025-02-26
updated: 2026-12-06
-->

# BP03A – Onboarding of a New Dataspace Participant - Providers (data - application - infrastructure) & Consumers

> **Trace:** [Requirements](../README.md) › BP03A · SIMPL-10765 (L0)
>
> **L0 Requirement** · PUBLISHED IN WEB SITE: **Yes** · Requirement Type: **Functional** · Impact on: **Business**
>
> **See also:** [Business process description](business-process.md) · [Dynamic view](bp03a-dynamic-view.md)

<!-- field: description -->
## Description

Link BP03A: BP03A – Onboarding of a new data space Participant - Providers (data - application - infrastructure) & Consumers - SIMPL - Confluence

---

<!-- field: linked_page -->
## BP03A - Onboarding of a new data space Participant - Providers (data - application - infrastructure) & Consumers 3.0

##### Summary of changes

| | | |
| --- | --- | --- |
| C1 | Monetisation integration into Participant onboarding | Extended the v1.0 of onboarding process to integrate the Governance Authority monetisation framework, ensuring that the applicable monetisation conditions are configured and agreed by the Participant, and that the monetisation lifecycle is initiated upon onboarding approval. |
| C2 | Add new outcomes in BP detailed view | Added &quot;Applicant account created&quot;, &quot;Onboarding request created&quot;, &quot;Participant onboarding approved&quot; outcomes to business process detailed view. |
| C3 | Add applicant account creation step and remove outcomes | Added &quot;Create the Applicant account&quot; step and remove &quot;Onboarding request created&quot;, &quot;Participant onboarding approved&quot; outcomes. |

#### Overview

![BP03A High Level - Onboarding of a new dataspace participant](media/BP03A__High-Level-Onboarding-of-a-new-dataspace-participant.jpg)

This business process covers the onboarding process for a new _Applicant_. Both _Providers_ and _Consumers_ can apply to a data space and will be referred to as (data space) _Applicants_ from here on.

It includes the following main steps:

- **Prepare & submit onboarding request:** The _Applicant_ submits the onboarding requests to the _Governance Authority_ for review.
- **Review onboarding request:** The _Governance Authority_ verifies the _Applicant_’s onboarding request against a predefined set of criteria and the alignment with the data space objectives.
- **Generate public/private keypair:** The _Applicant_ deploys and configures the Simpl-Open agent and uses the agent to generate a public/private key pair to enable encrypted communications and data integrity within the data space.
- **Create & sign security credentials:** The _Governance Authority_ creates and signs digital security credentials (e.g., x.509 certificates) that incorporate the _Applicant’s_ public key. These credentials serve as proof of identity and are validated through the issuance of certifications by the _Governance Authority_. The certifications ensure that the credentials are securely linked to the correct entity.
- **Store & install security credentials:** The _Applicant_ stores and installs the signed identity security credentials in its Simpl-Open Agent.

#### Actors

The following actors are involved:

- _Governance Authority_
- _Applicant_

#### Assumptions

The following assumptions are made:

- Data space _Applicants_ are assumed to be an organisation and not an individual person.
- The person/people acting on behalf of the _Applicant_, applying to the data space are assumed to be a member of the _Applicant_ organisation's directory.
- Data space specifications: The document(s) describing the data space’s objectives, candidature criteria and requirements applicable to an organisation for onboarding are developed and available to a potential A_pplicant_ (e.g., website publication).

#### Prerequisites

The following prerequisites must be fulfilled:

- **Data space is configured:** The _Governance Authority_ has defined the onboarding procedure, the active monetisation model(s), its associated Dunning policy and the identity attributes relevant for the data space (Business Process 2).

#### Details

The following shows the detailed business process diagram and gives the step descriptions.

![BP03A Detailed Level - Onboarding of a new dataspace participant](media/BP03A__Detailed-Level-Onboarding-of-a-new-dataspace-participant.jpg){width=500}

###### Trigger onboarding of a new data space Participant

The _Participant_ initiates the preparation and submission of the onboarding request.

###### BP03A.01 Create the Applicant account

The _Applicant_ creates an account in order to submit onboarding applications. The same account can be used to submit multiple applications.

###### BP03A.02 Prepare & submit onboarding request

The _Applicant_ prepares a comprehensive application to participate to the data space, by gathering the required information based on the documentation made available by the _Governance Authority_ (see prerequisite 1). After the preparation of the onboarding request, the _Applicant_ fills in the forms and provides any other documents that may be mandatory (following the rules that are defined by the _Governance Authority_) to the _Governance Authority_ for review.

###### BP03A.03 Monetisation model agreement

The _Governance Authority_ presents the configured monetisation model applicable to the Participant type of the _Applicant,_ who shall agree to the monetisation model's terms and conditions, its associated Dunning policy, and the handling of their data by the _Governance Authority_ for billing purposes. In addition, the _Applicant_ may select monetisation model options, such as periodicity or tier, if applicable. The agreement of the Applicant, the associated applicable monetisation model details, and the selected options are stored and recorded. Once the _Applicant_ agrees to the monentisation model proposed, the _Governance Authority_ may trigger the monetisation lifecycle accordingly.

###### BP03A.04 Review onboarding request

After receiving the onboarding request, the _Governance Authority_ starts the review process. It verifies the _Applicant_’s onboarding request against a predefined set of criteria and the alignment with the data space objectives (see prerequisite 1). The review process of the onboarding request can be either manually or automatically done by the _Governance Authority_. As an outcome of this step:

- The _Governance Authority_ can approve the onboarding request. If the request is approved, the process continues to the start of the billing cycle in step BP03A.04.
- The _Governance Authority_ reject the onboarding request. If the request is rejected, the process notifies the _Applicant_ about the rejection in step BP03A.12.
- In case deficiencies are found, the _Applicant_ shall also have the possibility to address them and start over the process from Step BP3A.01.

###### BP03A.05 Trigger monetisation lifecycle

The onboarding request triggers the start of BP14, which detects and triggers Payable Events (e.g. onboarding-related fee). The process continues to the identification of identity attributes in step BP03A.05.

###### BP03A.06 Identify identity attributes

As part of the approval process the _Governance Authority_ identifies the relevant identity attributes of the _Applicant_ that will be used for authentication of the _Applicant_.

###### BP03A.07 Agent deployment

If the application is approved, the _Applicant_ downloads the minimal set of modules from Simpl-Open that are required to have an operative Simpl _-_ Open _._ The _Applicant_ then deploys and configures the Simpl-Open modules on the _Applicant_'s infrastructure to establish the necessary environment for participating within the data space.

###### BP03A.08 Generate public/private keypair

The _Applicant_'s agent generates a public/private key pair to enable encrypted communications and data integrity within the data space. The private key is securely stored in the Simpl-Open agent. The _Applicant_ shares the public key with the _Governance Authority_ to request signed security credentials.

###### BP03A.09 Create & sign security credentials

The _Governance Authority_ creates and signs digital security credentials (e.g., x.509 certificates) that incorporate the _Applicant’s_ public key. These credentials serve as proof of identity and are validated through the issuance of certifications by the _Governance Authority_. The certifications ensure that the credentials are securely linked to the correct entity.

###### BP03A.10 Provide the security credentials

The _Governance Authority_ provides the signed security credentials to the _Applicant_. The security credentials are essential to ensure secure operations within the data space.

###### BP03A.11 Store & install security credentials

The _Applicant_ stores and installs the signed identity security credentials in its Simpl-Open Agent.

###### BP03A.12 Notification of successful onboarding

The _Applicant_ is notified that they are now fully onboarded to the data space and from now on are a _Participant._

###### BP03A.13 Notify onboarding request rejected

The _Applicant_ is notified that their onboarding request has been rejected.

#### Outcomes

- **Participant onboarded:** The _Participant_ onboarding has been completed, and the _Participant_ is fully onboarded.
- **Participant onboarding rejected:** The _Participant_ onboarding has been rejected, and cannot join the data space.
- **Applicant account created:** The _Applicant_ account has been created to manage onboarding requests

---

<!-- field: relations -->
## Relations

**Children**

- 🔗 [SIMPL-1286 - Onboarding of a new data space participant - attribute placement during onboarding](L1-SIMPL-1286/README.md) (L1 Requirement)
- 🔗 [SIMPL-1287 - Onboarding of a new data space participant - finalizing onboarding](L1-SIMPL-1287/README.md) (L1 Requirement)
- 🔗 [SIMPL-1288 - Onboarding of a new data space participant - review of the onboarding request](L1-SIMPL-1288/README.md) (L1 Requirement)
- 🔗 [SIMPL-1291 - Onboarding of a new data space participant - registration of onboarding request](L1-SIMPL-1291/README.md) (L1 Requirement)

## What this folder holds

This page is the L0 item SIMPL-10765, which stands for the business process. Under it are 4 high-level requirements (L1), each with its detailed requirements (L2), the Epics that deliver them and the user stories that build them. In total **229 items:** 1 L0, 4 L1, 16 L2, 39 Epic, 169 User story.

| L1 | High-level requirement | Items under it |
| --- | --- | --- |
| [SIMPL-1286](L1-SIMPL-1286/README.md) | Onboarding of a new data space participant - attribute placement during onboarding | 13 |
| [SIMPL-1287](L1-SIMPL-1287/README.md) | Onboarding of a new data space participant - finalizing onboarding | 79 |
| [SIMPL-1288](L1-SIMPL-1288/README.md) | Onboarding of a new data space participant - review of the onboarding request | 93 |
| [SIMPL-1291](L1-SIMPL-1291/README.md) | Onboarding of a new data space participant - registration of onboarding request | 39 |

## Tree

Every item, with its level and title. Expand an item to see what is under it. User stories also show how far their development is: Planned, In development or Developed.

<details open>
<summary><a href="README.md">SIMPL-10765</a> <b>L0</b> · BP03A – Onboarding of a New Dataspace Participant - Providers (data - application - infrastructure) &amp; Consumers</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-1286/README.md">SIMPL-1286</a> <b>L1</b> · Onboarding of a new data space participant - attribute placement during onboarding</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-1286/L2-SIMPL-1681/README.md">SIMPL-1681</a> <b>L2</b> · Attribute selection</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-1286/L2-SIMPL-1681/Epic-SIMPL-464/README.md">SIMPL-464</a> <b>Epic</b> · Dataspace governance authority selects attributes for onboarded participant</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1286/L2-SIMPL-1681/Epic-SIMPL-464/Story-SIMPL-1148/README.md">SIMPL-1148</a> <b>User story</b> · [UI] Onboarding administration dashboard for NOTARY role - viewing Identity Attributes for applicant partipant · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1286/L2-SIMPL-1681/Epic-SIMPL-464/Story-SIMPL-1152/README.md">SIMPL-1152</a> <b>User story</b> · [UI] Onboarding administration dashboard for NOTARY role - selecting Identity Attributes for applicant partipant · <i>Developed</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-1286/L2-SIMPL-1681/Epic-SIMPL-2231/README.md">SIMPL-2231</a> <b>Epic</b> · Automatic selection of attributes for automatically onboarded participant</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1286/L2-SIMPL-1681/Epic-SIMPL-2231/Story-SIMPL-8158/README.md">SIMPL-8158</a> <b>User story</b> · [API] Automatic selection of attributes for automatically onboarded participant · <i>Developed</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-1286/L2-SIMPL-1681/Epic-SIMPL-2611/README.md">SIMPL-2611</a> <b>Epic</b> · Managing identity attributes of participant types - UI</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1286/L2-SIMPL-1681/Epic-SIMPL-2611/Story-SIMPL-978/README.md">SIMPL-978</a> <b>User story</b> · [UI] Dataspace participant types page · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1286/L2-SIMPL-1681/Epic-SIMPL-2611/Story-SIMPL-979/README.md">SIMPL-979</a> <b>User story</b> · [UI] Dataspace participant types detail page · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1286/L2-SIMPL-1681/Epic-SIMPL-2611/Story-SIMPL-998/README.md">SIMPL-998</a> <b>User story</b> · [UI] Manage the assignment of Identity Attributes to a dataspace participant type · <i>Developed</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-1286/L2-SIMPL-1681/Epic-SIMPL-11365/README.md">SIMPL-11365</a> <b>Epic</b> · Dataspace governance authority selects attributes before approving the onboarding request</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1286/L2-SIMPL-1681/Epic-SIMPL-11365/Story-SIMPL-7929/README.md">SIMPL-7929</a> <b>User story</b> · [API] Governance Authority selects Security Identity Attributes before the approval of an Onboarding Request · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1286/L2-SIMPL-1681/Epic-SIMPL-11365/Story-SIMPL-8228/README.md">SIMPL-8228</a> <b>User story</b> · [UI] Governance Authority selects Security Identity Attributes before the approval of an Onboarding Request · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-1287/README.md">SIMPL-1287</a> <b>L1</b> · Onboarding of a new data space participant - finalizing onboarding</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-1287/L2-SIMPL-1682/README.md">SIMPL-1682</a> <b>L2</b> · Create credential request</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-1287/L2-SIMPL-1682/Epic-SIMPL-2234/README.md">SIMPL-2234</a> <b>Epic</b> · Approved applicant participant - create private/public keypair - UI</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1287/L2-SIMPL-1682/Epic-SIMPL-2234/Story-SIMPL-5509/README.md">SIMPL-5509</a> <b>User story</b> · [UI] Participant agent settings page - public/private keypair generation · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1287/L2-SIMPL-1682/Epic-SIMPL-2234/Story-SIMPL-12918/README.md">SIMPL-12918</a> <b>User story</b> · [UI][IMPROVEMENT] Participant generating a new public/private keypair · <i>Developed</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-1287/L2-SIMPL-1682/Epic-SIMPL-2235/README.md">SIMPL-2235</a> <b>Epic</b> · Approved applicant participant - store already created private/public keypair - UI</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1287/L2-SIMPL-1682/Epic-SIMPL-2235/Story-SIMPL-5511/README.md">SIMPL-5511</a> <b>User story</b> · [UI] Participant agent settings page - public/private keypair import · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1287/L2-SIMPL-1682/Epic-SIMPL-2235/Story-SIMPL-12892/README.md">SIMPL-12892</a> <b>User story</b> · [UI][IMPROVEMENT] Participant imports public/private keypair · <i>Developed</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-1287/L2-SIMPL-1682/Epic-SIMPL-2236/README.md">SIMPL-2236</a> <b>Epic</b> · Approved applicant participant  - create private/public keypair - API</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1287/L2-SIMPL-1682/Epic-SIMPL-2236/Story-SIMPL-5474/README.md">SIMPL-5474</a> <b>User story</b> · [API] Applicant dataspace participant creates a public/private keypair · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1287/L2-SIMPL-1682/Epic-SIMPL-2236/Story-SIMPL-12867/README.md">SIMPL-12867</a> <b>User story</b> · [API][IMPROVEMENT] Dataspace participant managing multiple keypairs · <i>Developed</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-1287/L2-SIMPL-1682/Epic-SIMPL-2237/README.md">SIMPL-2237</a> <b>Epic</b> · Approved applicant participant - store already created private/public keypair - API</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1287/L2-SIMPL-1682/Epic-SIMPL-2237/Story-SIMPL-5475/README.md">SIMPL-5475</a> <b>User story</b> · [API] Applicant dataspace participant imports a public/private keypair · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1287/L2-SIMPL-1682/Epic-SIMPL-2237/Story-SIMPL-13703/README.md">SIMPL-13703</a> <b>User story</b> · [API][IMPROVEMENT] Dataspace participant imports a public/private keypair · <i>Developed</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-1287/L2-SIMPL-1682/Epic-SIMPL-2238/README.md">SIMPL-2238</a> <b>Epic</b> · Approved applicant participant - create credentials creation request - UI</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1287/L2-SIMPL-1682/Epic-SIMPL-2238/Story-SIMPL-5518/README.md">SIMPL-5518</a> <b>User story</b> · [UI] Participant agent settings page - CSR generation · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1287/L2-SIMPL-1682/Epic-SIMPL-2238/Story-SIMPL-13971/README.md">SIMPL-13971</a> <b>User story</b> · [UI] Participant setting up the agent for the first time - export certificate signing request · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1287/L2-SIMPL-1682/Epic-SIMPL-2238/Story-SIMPL-14070/README.md">SIMPL-14070</a> <b>User story</b> · [UI][IMPROVEMENT] Participant exports a Certificate Signing Request from a selected keypair · <i>Developed</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-1287/L2-SIMPL-1682/Epic-SIMPL-2239/README.md">SIMPL-2239</a> <b>Epic</b> · Approved applicant participant - create credentials creation request - API</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1287/L2-SIMPL-1682/Epic-SIMPL-2239/Story-SIMPL-5482/README.md">SIMPL-5482</a> <b>User story</b> · [API] Applicant dataspace participant generate a CSR · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1287/L2-SIMPL-1682/Epic-SIMPL-2239/Story-SIMPL-12880/README.md">SIMPL-12880</a> <b>User story</b> · [API][REFACTORING] Participant generating a CSR for a specific keypair · <i>Developed</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-1287/L2-SIMPL-1682/Epic-SIMPL-32450/README.md">SIMPL-32450</a> <b>Epic</b> · Approved participant applicant submits credentials creation request</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1287/L2-SIMPL-1682/Epic-SIMPL-32450/Story-SIMPL-4636/README.md">SIMPL-4636</a> <b>User story</b> · [UI] Applicant dataspace participant submits a credentials request for my approved onboarding request · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1287/L2-SIMPL-1682/Epic-SIMPL-32450/Story-SIMPL-5488/README.md">SIMPL-5488</a> <b>User story</b> · [API] Applicant dataspace participant submits the credentials creation · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1287/L2-SIMPL-1682/Epic-SIMPL-32450/Story-SIMPL-15726/README.md">SIMPL-15726</a> <b>User story</b> · [UI][IMPROVEMENT] Prevent Certificate Signing Request upload if credentials are already installed · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1287/L2-SIMPL-1682/Epic-SIMPL-32450/Story-SIMPL-17944/README.md">SIMPL-17944</a> <b>User story</b> · [UI][REFACTOR] Applicant dataspace participant submits a credentials request · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-1287/L2-SIMPL-1683/README.md">SIMPL-1683</a> <b>L2</b> · Credential creation</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-1287/L2-SIMPL-1683/Epic-SIMPL-31749/README.md">SIMPL-31749</a> <b>Epic</b> · Governance Authority issues credentials to approved data space participant (Extension)</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1287/L2-SIMPL-1683/Epic-SIMPL-31749/Story-SIMPL-31738/README.md">SIMPL-31738</a> <b>User story</b> · [API][IMPROVEMENT] Governance Authority stores the organization agent's public url upon authority initialization · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1287/L2-SIMPL-1683/Epic-SIMPL-31749/Story-SIMPL-31739/README.md">SIMPL-31739</a> <b>User story</b> · [API][IMPROVEMENT] Governance Authority reads the organization agent's public url from the participants' list · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1287/L2-SIMPL-1683/Epic-SIMPL-31749/Story-SIMPL-31740/README.md">SIMPL-31740</a> <b>User story</b> · [UI] Governance Authority views the organization agent's public url · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1287/L2-SIMPL-1683/Epic-SIMPL-31749/Story-SIMPL-33146/README.md">SIMPL-33146</a> <b>User story</b> · [API][IMPROVEMENT] Governance Authority returns participant public gateway url via Tier 2 communication · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1287/L2-SIMPL-1683/Epic-SIMPL-31749/Story-SIMPL-33154/README.md">SIMPL-33154</a> <b>User story</b> · [API][IMPROVEMENT] Participant retrieves other participants' public gateway url (Tier1) · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1287/L2-SIMPL-1683/Epic-SIMPL-31749/Story-SIMPL-33163/README.md">SIMPL-33163</a> <b>User story</b> · [API][IMPROVEMENT] Participant sets its public gateway url via Tier 2 communication · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1287/L2-SIMPL-1683/Epic-SIMPL-31749/Story-SIMPL-33263/README.md">SIMPL-33263</a> <b>User story</b> · [API] Governance Authority exposes ParticipantCredential schema · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1287/L2-SIMPL-1683/Epic-SIMPL-31749/Story-SIMPL-33286/README.md">SIMPL-33286</a> <b>User story</b> · [API] Governance Authority exposes DataspaceCredential schema · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1287/L2-SIMPL-1683/Epic-SIMPL-31749/Story-SIMPL-33287/README.md">SIMPL-33287</a> <b>User story</b> · [API] Governance Authority exposes TrustRelationCredential schema · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1287/L2-SIMPL-1683/Epic-SIMPL-31749/Story-SIMPL-33288/README.md">SIMPL-33288</a> <b>User story</b> · [API] Governance Authority exposes contexts for VCs · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1287/L2-SIMPL-1683/Epic-SIMPL-31749/Story-SIMPL-33289/README.md">SIMPL-33289</a> <b>User story</b> · [API] Governance Authority issues verifiable credentials · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1287/L2-SIMPL-1683/Epic-SIMPL-31749/Story-SIMPL-33290/README.md">SIMPL-33290</a> <b>User story</b> · [API] Participant agent retrieve ParticipantCredential in Tier2 (mtls) · <i>Developed</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-1287/L2-SIMPL-1683/Epic-SIMPL-32443/README.md">SIMPL-32443</a> <b>Epic</b> · Governance Authority issues credentials to approved data space participant</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1287/L2-SIMPL-1683/Epic-SIMPL-32443/Story-SIMPL-324/README.md">SIMPL-324</a> <b>User story</b> · [UI] Onboarding administration dashboard for NOTARY role – initialize the credentials creation · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-1287/L2-SIMPL-1684/README.md">SIMPL-1684</a> <b>L2</b> · Credential request - tracking by participant</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-1287/L2-SIMPL-1684/Epic-SIMPL-2257/README.md">SIMPL-2257</a> <b>Epic</b> · The onboarded participant stores its credentials in its agent</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1287/L2-SIMPL-1684/Epic-SIMPL-2257/Story-SIMPL-268/README.md">SIMPL-268</a> <b>User story</b> · [UI] Applicant dataspace participant user with &quot;approved&quot; onboarding request download credentials archive · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1287/L2-SIMPL-1684/Epic-SIMPL-2257/Story-SIMPL-269/README.md">SIMPL-269</a> <b>User story</b> · [UI] Applicant dataspace participant user with &quot;rejected&quot; onboarding request download credentials archive · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1287/L2-SIMPL-1684/Epic-SIMPL-2257/Story-SIMPL-282/README.md">SIMPL-282</a> <b>User story</b> · [UI] Onboarded participant user installs the credentials (Tier2) · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1287/L2-SIMPL-1684/Epic-SIMPL-2257/Story-SIMPL-2837/README.md">SIMPL-2837</a> <b>User story</b> · [UI] Onboarded participant user initialize the local attribute copy · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1287/L2-SIMPL-1684/Epic-SIMPL-2257/Story-SIMPL-4042/README.md">SIMPL-4042</a> <b>User story</b> · [UI] Onboarded participant agent communicates keycloak public key to Dataspace Governance Authority · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1287/L2-SIMPL-1684/Epic-SIMPL-2257/Story-SIMPL-5594/README.md">SIMPL-5594</a> <b>User story</b> · [UI] Dataspace participant downloads credentials · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1287/L2-SIMPL-1684/Epic-SIMPL-2257/Story-SIMPL-5595/README.md">SIMPL-5595</a> <b>User story</b> · [UI] Dataspace participant installs the newer credential · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1287/L2-SIMPL-1684/Epic-SIMPL-2257/Story-SIMPL-13973/README.md">SIMPL-13973</a> <b>User story</b> · [UI] Participant setting up the agent for the first time - install credentials · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1287/L2-SIMPL-1684/Epic-SIMPL-2257/Story-SIMPL-14459/README.md">SIMPL-14459</a> <b>User story</b> · [API] Participant agent communicates its Tier 1 public key to the Dataspace Governance Authority · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1287/L2-SIMPL-1684/Epic-SIMPL-2257/Story-SIMPL-14685/README.md">SIMPL-14685</a> <b>User story</b> · [API][IMPROVEMENT] Participant agent notifies the governance authority about the new credential before credential installation · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1287/L2-SIMPL-1684/Epic-SIMPL-2257/Story-SIMPL-15669/README.md">SIMPL-15669</a> <b>User story</b> · [UI][IMPROVEMENT] Participant agent verifies credential validity via OCSP before installation · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1287/L2-SIMPL-1684/Epic-SIMPL-2257/Story-SIMPL-17750/README.md">SIMPL-17750</a> <b>User story</b> · [UI][IMPROVEMENT] Disable Download participant credential for APPLICANT once credential is installed · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1287/L2-SIMPL-1684/Epic-SIMPL-2257/Story-SIMPL-17945/README.md">SIMPL-17945</a> <b>User story</b> · [UI][REFACTOR] Dataspace participant downloads credentials · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1287/L2-SIMPL-1684/Epic-SIMPL-2257/Story-SIMPL-22408/README.md">SIMPL-22408</a> <b>User story</b> · [UI][IMPROVEMENT] Dataspace participant downloads credentials · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1287/L2-SIMPL-1685/README.md">SIMPL-1685</a> <b>L2</b> · Credential request - notification of completion</div>
<details>
<summary><a href="L1-SIMPL-1287/L2-SIMPL-1686/README.md">SIMPL-1686</a> <b>L2</b> · Credentials installation and review - services</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-1287/L2-SIMPL-1686/Epic-SIMPL-2260/README.md">SIMPL-2260</a> <b>Epic</b> · Applicant participant installs the received credentials</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1287/L2-SIMPL-1686/Epic-SIMPL-2260/Story-SIMPL-280/README.md">SIMPL-280</a> <b>User story</b> · [UI] Onboarded participant user access agent functionalities without credentials installed · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1287/L2-SIMPL-1686/Epic-SIMPL-2260/Story-SIMPL-281/README.md">SIMPL-281</a> <b>User story</b> · [UI] Onboarded participant user initialize the credentials installation (Tier2) · <i>Developed</i></div>
</blockquote>
</details>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1287/L2-SIMPL-1686/Epic-SIMPL-32442/README.md">SIMPL-32442</a> <b>Epic</b> · Applicant participant installs the received credential (Extension)</div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-1287/L2-SIMPL-1687/README.md">SIMPL-1687</a> <b>L2</b> · Credentials installation and review - status and information</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-1287/L2-SIMPL-1687/Epic-SIMPL-462/README.md">SIMPL-462</a> <b>Epic</b> · Tier2 credential status page</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1287/L2-SIMPL-1687/Epic-SIMPL-462/Story-SIMPL-284/README.md">SIMPL-284</a> <b>User story</b> · [UI] Dataspace participant agent user with specific role request the own agent &quot;/echo&quot; service · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1287/L2-SIMPL-1687/Epic-SIMPL-462/Story-SIMPL-285/README.md">SIMPL-285</a> <b>User story</b> · [UI] Dataspace participant agent user request the dataspace governance authority &quot;/echo&quot; service · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1287/L2-SIMPL-1687/Epic-SIMPL-462/Story-SIMPL-327/README.md">SIMPL-327</a> <b>User story</b> · [UI] Dataspace participant agent user request the own agent &quot;/echo&quot; service · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1287/L2-SIMPL-1687/Epic-SIMPL-462/Story-SIMPL-328/README.md">SIMPL-328</a> <b>User story</b> · [UI] Dataspace participant agent user with specific role request the dataspace governance authority &quot;/echo&quot; service · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1287/L2-SIMPL-1687/Epic-SIMPL-462/Story-SIMPL-479/README.md">SIMPL-479</a> <b>User story</b> · [UI] Verify secure connection to Dataspace Governance Authority · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1287/L2-SIMPL-1687/Epic-SIMPL-462/Story-SIMPL-3907/README.md">SIMPL-3907</a> <b>User story</b> · [UI] Verify secure connection to Dataspace Governance Authority - user without specific role · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1287/L2-SIMPL-1687/Epic-SIMPL-462/Story-SIMPL-3908/README.md">SIMPL-3908</a> <b>User story</b> · [UI] Verify secure connection to Dataspace Governance Authority - user with specific role · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1287/L2-SIMPL-1687/Epic-SIMPL-462/Story-SIMPL-4610/README.md">SIMPL-4610</a> <b>User story</b> · [UI] [IMPROVEMENT] Verify secure connection to Dataspace Governance Authority - authority is down · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1287/L2-SIMPL-1687/Epic-SIMPL-462/Story-SIMPL-4611/README.md">SIMPL-4611</a> <b>User story</b> · [UI] [IMPROVEMENT] Verify secure connection to Dataspace Governance Authority - Tier1 information shows the users identity attributes · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1287/L2-SIMPL-1687/Epic-SIMPL-462/Story-SIMPL-5150/README.md">SIMPL-5150</a> <b>User story</b> · [API] Verify secure connection to Dataspace Governance Authority - authority is down · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1287/L2-SIMPL-1687/Epic-SIMPL-462/Story-SIMPL-17650/README.md">SIMPL-17650</a> <b>User story</b> · [API] Participant user retrieves dataspace echo diagnostics · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1287/L2-SIMPL-1687/Epic-SIMPL-462/Story-SIMPL-17686/README.md">SIMPL-17686</a> <b>User story</b> · [API] Dataspace participant agent retrieves its information and identity attributes · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1287/L2-SIMPL-1687/Epic-SIMPL-462/Story-SIMPL-17947/README.md">SIMPL-17947</a> <b>User story</b> · [UI][REFACTOR] Verify secure connection to Dataspace Governance Authority · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1287/L2-SIMPL-1688/README.md">SIMPL-1688</a> <b>L2</b> · Credentials installation and review - identity attributes check</div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-1288/README.md">SIMPL-1288</a> <b>L1</b> · Onboarding of a new data space participant - review of the onboarding request</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-1288/L2-SIMPL-1674/README.md">SIMPL-1674</a> <b>L2</b> · Onboarding request - tracking by applicant</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-1288/L2-SIMPL-1674/Epic-SIMPL-2189/README.md">SIMPL-2189</a> <b>Epic</b> · Applicant reviews onboarding request details</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1288/L2-SIMPL-1674/Epic-SIMPL-2189/Story-SIMPL-256/README.md">SIMPL-256</a> <b>User story</b> · [UI] Dataspace participant user view ressources/documentation · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1288/L2-SIMPL-1674/Epic-SIMPL-2189/Story-SIMPL-263/README.md">SIMPL-263</a> <b>User story</b> · [UI] Applicant dataspace participant user view &quot;in progress&quot; onboarding request · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1288/L2-SIMPL-1674/Epic-SIMPL-2189/Story-SIMPL-264/README.md">SIMPL-264</a> <b>User story</b> · [UI] Applicant dataspace participant user view &quot;approved&quot; onboarding request · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1288/L2-SIMPL-1674/Epic-SIMPL-2189/Story-SIMPL-266/README.md">SIMPL-266</a> <b>User story</b> · [UI] Applicant dataspace participant user view &quot;rejected&quot; onboarding request · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1288/L2-SIMPL-1674/Epic-SIMPL-2189/Story-SIMPL-4637/README.md">SIMPL-4637</a> <b>User story</b> · [UI] Onboarding request summary page · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1288/L2-SIMPL-1674/Epic-SIMPL-2189/Story-SIMPL-4652/README.md">SIMPL-4652</a> <b>User story</b> · [UI] Dataspace Governace Authority view all the documents attached to an onboarding request · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1288/L2-SIMPL-1674/Epic-SIMPL-2189/Story-SIMPL-4653/README.md">SIMPL-4653</a> <b>User story</b> · [UI] Applicant dataspace participant view all the documents attached to an onboarding request · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1288/L2-SIMPL-1674/Epic-SIMPL-2189/Story-SIMPL-4699/README.md">SIMPL-4699</a> <b>User story</b> · [UI] Applicant dataspace participant see rejection cause in the reject onboarding request · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1288/L2-SIMPL-1674/Epic-SIMPL-2189/Story-SIMPL-5236/README.md">SIMPL-5236</a> <b>User story</b> · [API] Management API for Onboarding Request · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1288/L2-SIMPL-1674/Epic-SIMPL-2189/Story-SIMPL-18329/README.md">SIMPL-18329</a> <b>User story</b> · [UI] [IMPROVEMENT] Applicant reads application instructions on an onboarding request · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1288/L2-SIMPL-1674/Epic-SIMPL-2189/Story-SIMPL-19809/README.md">SIMPL-19809</a> <b>User story</b> · [API] [IMPROVEMENT] Applicant reads application instructions on an onboarding request · <i>Developed</i></div>
</blockquote>
</details>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1288/L2-SIMPL-1674/Epic-SIMPL-2190/README.md">SIMPL-2190</a> <b>Epic</b> · Onboarding review lifecycle - UI</div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1288/L2-SIMPL-1674/Epic-SIMPL-2192/README.md">SIMPL-2192</a> <b>Epic</b> · Onboarding review lifecycle - API</div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-1288/L2-SIMPL-1676/README.md">SIMPL-1676</a> <b>L2</b> · Onboarding requests - verification support</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-1288/L2-SIMPL-1676/Epic-SIMPL-2205/README.md">SIMPL-2205</a> <b>Epic</b> · Requesting for/Providing new resources/documentation to the onboarding requests</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1288/L2-SIMPL-1676/Epic-SIMPL-2205/Story-SIMPL-4649/README.md">SIMPL-4649</a> <b>User story</b> · [UI] Dataspace Governace Authority request more documents for an onboarding request · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1288/L2-SIMPL-1676/Epic-SIMPL-2205/Story-SIMPL-4650/README.md">SIMPL-4650</a> <b>User story</b> · [UI] Applicant dataspace participant fill the request of more documents · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1288/L2-SIMPL-1676/Epic-SIMPL-2205/Story-SIMPL-5190/README.md">SIMPL-5190</a> <b>User story</b> · [API] Dataspace Governance Authority requests additional documents for an onboarding request · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1288/L2-SIMPL-1676/Epic-SIMPL-2205/Story-SIMPL-5193/README.md">SIMPL-5193</a> <b>User story</b> · [API] Applicant dataspace participant adds document · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1288/L2-SIMPL-1676/Epic-SIMPL-2205/Story-SIMPL-6270/README.md">SIMPL-6270</a> <b>User story</b> · [API] Governance Authority requests a revision of the onboarding request to the Applicant · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1288/L2-SIMPL-1676/Epic-SIMPL-2205/Story-SIMPL-6273/README.md">SIMPL-6273</a> <b>User story</b> · [API] Manage the Onboarding Request states as a state machine · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1288/L2-SIMPL-1676/Epic-SIMPL-2205/Story-SIMPL-6275/README.md">SIMPL-6275</a> <b>User story</b> · [API] Applicant submits onboarding request for review · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1288/L2-SIMPL-1676/Epic-SIMPL-2205/Story-SIMPL-6283/README.md">SIMPL-6283</a> <b>User story</b> · [UI] Governance Authority asks for a revision of the onboarding request to the Applicant · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1288/L2-SIMPL-1676/Epic-SIMPL-2205/Story-SIMPL-6284/README.md">SIMPL-6284</a> <b>User story</b> · [UI] Applicant submits onboarding request for review · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1288/L2-SIMPL-1676/Epic-SIMPL-2205/Story-SIMPL-13256/README.md">SIMPL-13256</a> <b>User story</b> · [UI] [IMPROVEMENT] Ensure notary understands finalization step to request applicant revision of an onboarding request · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1288/L2-SIMPL-1676/Epic-SIMPL-2205/Story-SIMPL-13257/README.md">SIMPL-13257</a> <b>User story</b> · [UI] [IMPROVEMENT] Ensure applicant understands new documents can be uploaded after notary revision request · <i>Developed</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-1288/L2-SIMPL-1676/Epic-SIMPL-2206/README.md">SIMPL-2206</a> <b>Epic</b> · Dataspace governance authority and Applicant Participants make comment on onboarding request procedure - UI</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1288/L2-SIMPL-1676/Epic-SIMPL-2206/Story-SIMPL-4655/README.md">SIMPL-4655</a> <b>User story</b> · [UI] Dataspace Governace Authority write comments into an onboarding request · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1288/L2-SIMPL-1676/Epic-SIMPL-2206/Story-SIMPL-4690/README.md">SIMPL-4690</a> <b>User story</b> · [UI] Applicant dataspace participant write comments into an onboarding request · <i>Developed</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-1288/L2-SIMPL-1676/Epic-SIMPL-2208/README.md">SIMPL-2208</a> <b>Epic</b> · Dataspace governance authority and Applicant Participants make comment on onboarding request procedure - API</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1288/L2-SIMPL-1676/Epic-SIMPL-2208/Story-SIMPL-5152/README.md">SIMPL-5152</a> <b>User story</b> · [API] Adding a comment to an onboarding request · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-1288/L2-SIMPL-1677/README.md">SIMPL-1677</a> <b>L2</b> · Onboarding requests - manual approval support</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-1288/L2-SIMPL-1677/Epic-SIMPL-2209/README.md">SIMPL-2209</a> <b>Epic</b> · Approving onboarding request procedure - UI</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1288/L2-SIMPL-1677/Epic-SIMPL-2209/Story-SIMPL-271/README.md">SIMPL-271</a> <b>User story</b> · [UI] Onboarding administration dashboard for users without NOTARY role – access denied · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1288/L2-SIMPL-1677/Epic-SIMPL-2209/Story-SIMPL-272/README.md">SIMPL-272</a> <b>User story</b> · [UI] Onboarding administration dashboard for users with NOTARY role – access granted · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1288/L2-SIMPL-1677/Epic-SIMPL-2209/Story-SIMPL-273/README.md">SIMPL-273</a> <b>User story</b> · [UI] Onboarding administration dashboard for NOTARY role – no requests · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1288/L2-SIMPL-1677/Epic-SIMPL-2209/Story-SIMPL-274/README.md">SIMPL-274</a> <b>User story</b> · [UI] Onboarding administration dashboard for NOTARY role – requests are present · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1288/L2-SIMPL-1677/Epic-SIMPL-2209/Story-SIMPL-275/README.md">SIMPL-275</a> <b>User story</b> · [UI] Onboarding administration dashboard for NOTARY role – requests ordering · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1288/L2-SIMPL-1677/Epic-SIMPL-2209/Story-SIMPL-276/README.md">SIMPL-276</a> <b>User story</b> · [UI] Onboarding administration dashboard for NOTARY role – requests filtering · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1288/L2-SIMPL-1677/Epic-SIMPL-2209/Story-SIMPL-277/README.md">SIMPL-277</a> <b>User story</b> · [UI] Onboarding administration dashboard for NOTARY role – requests detail · <i>Developed</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-1288/L2-SIMPL-1677/Epic-SIMPL-2210/README.md">SIMPL-2210</a> <b>Epic</b> · Approving onboarding request procedure - API</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1288/L2-SIMPL-1677/Epic-SIMPL-2210/Story-SIMPL-5504/README.md">SIMPL-5504</a> <b>User story</b> · [API] Dataspace Governance Authority approves an onboarding request · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-1288/L2-SIMPL-1679/README.md">SIMPL-1679</a> <b>L2</b> · Onboarding requests - rejection support</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-1288/L2-SIMPL-1679/Epic-SIMPL-2217/README.md">SIMPL-2217</a> <b>Epic</b> · Rejecting onboarding request</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1288/L2-SIMPL-1679/Epic-SIMPL-2217/Story-SIMPL-278/README.md">SIMPL-278</a> <b>User story</b> · [UI] Onboarding administration dashboard for NOTARY role – requests approval and rejection · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1288/L2-SIMPL-1679/Epic-SIMPL-2217/Story-SIMPL-4697/README.md">SIMPL-4697</a> <b>User story</b> · [UI] Dataspace Governace Authority write a rejection cause in a rejected onboarding request · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1288/L2-SIMPL-1679/Epic-SIMPL-2217/Story-SIMPL-5505/README.md">SIMPL-5505</a> <b>User story</b> · [API] Dataspace Governance Authority rejects an onboarding request · <i>Developed</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-1288/L2-SIMPL-1679/Epic-SIMPL-2223/README.md">SIMPL-2223</a> <b>Epic</b> · Background service rejecting onboarding requests after expiration timeframe</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1288/L2-SIMPL-1679/Epic-SIMPL-2223/Story-SIMPL-6248/README.md">SIMPL-6248</a> <b>User story</b> · [API] Automatic rejection of stale onboarding requests · <i>Developed</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-1288/L2-SIMPL-1679/Epic-SIMPL-2227/README.md">SIMPL-2227</a> <b>Epic</b> · Rejecting onboarding request – setting an expiration timeframe</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1288/L2-SIMPL-1679/Epic-SIMPL-2227/Story-SIMPL-5691/README.md">SIMPL-5691</a> <b>User story</b> · [API] Dataspace Governance Authority sets an expiration timeframe for an Onboarding procedure template · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1288/L2-SIMPL-1679/Epic-SIMPL-2227/Story-SIMPL-5693/README.md">SIMPL-5693</a> <b>User story</b> · [API] Dataspace Governance Authority sets an expiration timeframe for an Onboarding requests · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1288/L2-SIMPL-1679/Epic-SIMPL-2227/Story-SIMPL-9745/README.md">SIMPL-9745</a> <b>User story</b> · [API] IMPROVEMENT Governance Authority selects time unit while configuring onboarding procedure expiration timeframe · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1288/L2-SIMPL-1679/Epic-SIMPL-2227/Story-SIMPL-9746/README.md">SIMPL-9746</a> <b>User story</b> · [UI] IMPROVEMENT Governance Authority selects time unit while configuring onboarding procedure expiration timeframe · <i>Developed</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-1288/L2-SIMPL-1679/Epic-SIMPL-10114/README.md">SIMPL-10114</a> <b>Epic</b> · Background service deleting rejected onboarding requests</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1288/L2-SIMPL-1679/Epic-SIMPL-10114/Story-SIMPL-10115/README.md">SIMPL-10115</a> <b>User story</b> · [API] Background service deleting rejected onboarding requests · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-1288/L2-SIMPL-10489/README.md">SIMPL-10489</a> <b>L2</b> · Onboarding request automated validation</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-1288/L2-SIMPL-10489/Epic-SIMPL-2199/README.md">SIMPL-2199</a> <b>Epic</b> · Evaluate validation rules upon applicant submission</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1288/L2-SIMPL-10489/Epic-SIMPL-2199/Story-SIMPL-6362/README.md">SIMPL-6362</a> <b>User story</b> · [API] Governance Authority executes validation rules manually in case of Error · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1288/L2-SIMPL-10489/Epic-SIMPL-2199/Story-SIMPL-7924/README.md">SIMPL-7924</a> <b>User story</b> · [API] Applicant submits onboarding request with validation rules for review · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1288/L2-SIMPL-10489/Epic-SIMPL-2199/Story-SIMPL-8226/README.md">SIMPL-8226</a> <b>User story</b> · [UI] Governance Authority executes validation rules manually in case of Error · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1288/L2-SIMPL-10489/Epic-SIMPL-2199/Story-SIMPL-10611/README.md">SIMPL-10611</a> <b>User story</b> · [API] Evaluate rule execution results to determine and update the onboarding request status · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1288/L2-SIMPL-10489/Epic-SIMPL-2199/Story-SIMPL-10820/README.md">SIMPL-10820</a> <b>User story</b> · [API] Applicant re-submits onboarding request with validation rules for review · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1288/L2-SIMPL-10489/Epic-SIMPL-2199/Story-SIMPL-10821/README.md">SIMPL-10821</a> <b>User story</b> · [API] Applicant submits onboarding request without validation rules for review · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1288/L2-SIMPL-10489/Epic-SIMPL-2199/Story-SIMPL-12206/README.md">SIMPL-12206</a> <b>User story</b> · [API] Background service aborting rule evaluation of onboarding request stuck in the EVALUATING state · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1288/L2-SIMPL-10489/Epic-SIMPL-2199/Story-SIMPL-20623/README.md">SIMPL-20623</a> <b>User story</b> · [API] Background service evaluates eIDAS rules · <i>Developed</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-1288/L2-SIMPL-10489/Epic-SIMPL-8529/README.md">SIMPL-8529</a> <b>Epic</b> · Governance Authority checks the outcome of rules execution for an onboarding request</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1288/L2-SIMPL-10489/Epic-SIMPL-8529/Story-SIMPL-7925/README.md">SIMPL-7925</a> <b>User story</b> · [API] Governance Authority views document validation status for content check rules · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1288/L2-SIMPL-10489/Epic-SIMPL-8529/Story-SIMPL-8224/README.md">SIMPL-8224</a> <b>User story</b> · [UI] Governance Authority views document validation status for content check rules · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1288/L2-SIMPL-10489/Epic-SIMPL-8529/Story-SIMPL-8502/README.md">SIMPL-8502</a> <b>User story</b> · [API] Governance Authority views document content validation status for composite rules · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1288/L2-SIMPL-10489/Epic-SIMPL-8529/Story-SIMPL-10552/README.md">SIMPL-10552</a> <b>User story</b> · [API] Governance Authority views document validation status for presence check rules · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1288/L2-SIMPL-10489/Epic-SIMPL-8529/Story-SIMPL-10553/README.md">SIMPL-10553</a> <b>User story</b> · [UI] Governance Authority views document validation status for presence rules · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1288/L2-SIMPL-10489/Epic-SIMPL-8529/Story-SIMPL-10556/README.md">SIMPL-10556</a> <b>User story</b> · [UI] Governance Authority views document validation status for composite rules · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1288/L2-SIMPL-10489/Epic-SIMPL-8529/Story-SIMPL-20258/README.md">SIMPL-20258</a> <b>User story</b> · [UI] Governance authority views validation status for eIDAS rules · <i>Developed</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-1288/L2-SIMPL-10489/Epic-SIMPL-8530/README.md">SIMPL-8530</a> <b>Epic</b> · Participant checks the outcome of rules execution for its onboarding requests</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1288/L2-SIMPL-10489/Epic-SIMPL-8530/Story-SIMPL-6365/README.md">SIMPL-6365</a> <b>User story</b> · [API] Applicant views document content validation status for content check rules · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1288/L2-SIMPL-10489/Epic-SIMPL-8530/Story-SIMPL-8225/README.md">SIMPL-8225</a> <b>User story</b> · [UI] Applicant views document content validation status for content check rules · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1288/L2-SIMPL-10489/Epic-SIMPL-8530/Story-SIMPL-10966/README.md">SIMPL-10966</a> <b>User story</b> · [API] Applicant views document content validation status for presence check rules · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1288/L2-SIMPL-10489/Epic-SIMPL-8530/Story-SIMPL-10967/README.md">SIMPL-10967</a> <b>User story</b> · [API] Applicant views document content validation status for composite rules · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1288/L2-SIMPL-10489/Epic-SIMPL-8530/Story-SIMPL-10978/README.md">SIMPL-10978</a> <b>User story</b> · [UI] Applicant views document content validation status for presence check rules · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1288/L2-SIMPL-10489/Epic-SIMPL-8530/Story-SIMPL-10979/README.md">SIMPL-10979</a> <b>User story</b> · [UI] Applicant views document content validation status for composite rules · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1288/L2-SIMPL-10489/Epic-SIMPL-8530/Story-SIMPL-20255/README.md">SIMPL-20255</a> <b>User story</b> · [UI] Applicant views validation status for eIDAS rules · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-1288/L2-SIMPL-10497/README.md">SIMPL-10497</a> <b>L2</b> · Onboarding request notifications and warnings</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-1288/L2-SIMPL-10497/Epic-SIMPL-2203/README.md">SIMPL-2203</a> <b>Epic</b> · Monitoring and warning of onboarding request with a new comment</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1288/L2-SIMPL-10497/Epic-SIMPL-2203/Story-SIMPL-6346/README.md">SIMPL-6346</a> <b>User story</b> · Governance Authority warned when new comment is inserted · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1288/L2-SIMPL-10497/Epic-SIMPL-2203/Story-SIMPL-6351/README.md">SIMPL-6351</a> <b>User story</b> · Applicant warned when new comment is inserted · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1288/L2-SIMPL-10497/Epic-SIMPL-2203/Story-SIMPL-6619/README.md">SIMPL-6619</a> <b>User story</b> · [API] Event Log for new comments · <i>Developed</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-1288/L2-SIMPL-10497/Epic-SIMPL-19831/README.md">SIMPL-19831</a> <b>Epic</b> · Monitoring and warning of onboarding request status change</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1288/L2-SIMPL-10497/Epic-SIMPL-19831/Story-SIMPL-6620/README.md">SIMPL-6620</a> <b>User story</b> · [API] Event Log for status changes · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1288/L2-SIMPL-10497/Epic-SIMPL-19831/Story-SIMPL-19832/README.md">SIMPL-19832</a> <b>User story</b> · Governance Authority warned when onboarding request status changes · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1288/L2-SIMPL-10497/Epic-SIMPL-19831/Story-SIMPL-19833/README.md">SIMPL-19833</a> <b>User story</b> · Applicant warned when onboarding request status changes · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-1291/README.md">SIMPL-1291</a> <b>L1</b> · Onboarding of a new data space participant - registration of onboarding request</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-1291/L2-SIMPL-1672/README.md">SIMPL-1672</a> <b>L2</b> · View the onboarding process documentation and initiate the onboarding</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-1291/L2-SIMPL-1672/Epic-SIMPL-2179/README.md">SIMPL-2179</a> <b>Epic</b> · Starting onboarding procedure</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1291/L2-SIMPL-1672/Epic-SIMPL-2179/Story-SIMPL-257/README.md">SIMPL-257</a> <b>User story</b> · [UI] Applicant dataspace participant user requests for onboarding credentials · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1291/L2-SIMPL-1672/Epic-SIMPL-2179/Story-SIMPL-259/README.md">SIMPL-259</a> <b>User story</b> · [UI] Applicant dataspace participant user access Public Dataspace Onboarding Site - access denied · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1291/L2-SIMPL-1672/Epic-SIMPL-2179/Story-SIMPL-260/README.md">SIMPL-260</a> <b>User story</b> · [UI] Applicant dataspace participant user access Public Dataspace Onboarding Site - access granted · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1291/L2-SIMPL-1672/Epic-SIMPL-2179/Story-SIMPL-2815/README.md">SIMPL-2815</a> <b>User story</b> · [UI] Improvement on Applicant dataspace participant user requests for onboarding credentials · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1291/L2-SIMPL-1672/Epic-SIMPL-2179/Story-SIMPL-3910/README.md">SIMPL-3910</a> <b>User story</b> · [UI] [Improvement] Applicant dataspace participant user requests for onboarding credentials · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1291/L2-SIMPL-1672/Epic-SIMPL-2179/Story-SIMPL-5698/README.md">SIMPL-5698</a> <b>User story</b> · [UI] Applicant dataspace participant creates and submits an onboarding request · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1291/L2-SIMPL-1672/Epic-SIMPL-2179/Story-SIMPL-15909/README.md">SIMPL-15909</a> <b>User story</b> · [UI][IMPROVEMENT] Applicant dataspace participant user registration field validation refinement · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1291/L2-SIMPL-1672/Epic-SIMPL-2179/Story-SIMPL-18603/README.md">SIMPL-18603</a> <b>User story</b> · [UI][IMPROVEMENT] Applicant dataspace participant user registration flow without greetings page · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-1291/L2-SIMPL-1673/README.md">SIMPL-1673</a> <b>L2</b> · Register onboarding application</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-1291/L2-SIMPL-1673/Epic-SIMPL-2186/README.md">SIMPL-2186</a> <b>Epic</b> · Onboarding review initialization</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1291/L2-SIMPL-1673/Epic-SIMPL-2186/Story-SIMPL-261/README.md">SIMPL-261</a> <b>User story</b> · [UI] User Responsible for Onboarding Completes the Onboarding Request Form · <i>Developed</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-1291/L2-SIMPL-1673/Epic-SIMPL-2187/README.md">SIMPL-2187</a> <b>Epic</b> · Onboarding process submission</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1291/L2-SIMPL-1673/Epic-SIMPL-2187/Story-SIMPL-5123/README.md">SIMPL-5123</a> <b>User story</b> · [API] Creating an onboarding request · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1291/L2-SIMPL-1673/Epic-SIMPL-2187/Story-SIMPL-23307/README.md">SIMPL-23307</a> <b>User story</b> · [API][IMPROVEMENT] Create onboarding request by referencing the onboarding template · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1291/L2-SIMPL-1673/Epic-SIMPL-2187/Story-SIMPL-24286/README.md">SIMPL-24286</a> <b>User story</b> · [UI][IMPROVEMENT] Create onboarding request by referencing the onboarding template id · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1291/L2-SIMPL-1673/Epic-SIMPL-2187/Story-SIMPL-24290/README.md">SIMPL-24290</a> <b>User story</b> · [API][IMPROVEMENT] Applicant fetches the list of onboarding procedure templates · <i>Developed</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-1291/L2-SIMPL-1673/Epic-SIMPL-19151/README.md">SIMPL-19151</a> <b>Epic</b> · Onboarding organizations via eIDAS</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1291/L2-SIMPL-1673/Epic-SIMPL-19151/Story-SIMPL-20243/README.md">SIMPL-20243</a> <b>User story</b> · [UI] Applicant uploads and reads eIDAS document on their onboarding procedure · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1291/L2-SIMPL-1673/Epic-SIMPL-19151/Story-SIMPL-20249/README.md">SIMPL-20249</a> <b>User story</b> · [API] Applicant uploads eIDAS document on onboarding procedure template · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1291/L2-SIMPL-1673/Epic-SIMPL-19151/Story-SIMPL-20596/README.md">SIMPL-20596</a> <b>User story</b> · [API] Governance Authority Users reads eIDAS attributes from the uploaded eIDAS document · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1291/L2-SIMPL-1673/Epic-SIMPL-19151/Story-SIMPL-20636/README.md">SIMPL-20636</a> <b>User story</b> · [API] Applicant logged in with eIDAS retrieves application info to prefill onboarding creation form · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1291/L2-SIMPL-1673/Epic-SIMPL-19151/Story-SIMPL-21599/README.md">SIMPL-21599</a> <b>User story</b> · [UI] Governance Authority views eIDAS attributes from the uploaded eIDAS document · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1291/L2-SIMPL-1673/Epic-SIMPL-19151/Story-SIMPL-21602/README.md">SIMPL-21602</a> <b>User story</b> · [API] Applicant authenticated with eIDAS creates onboarding request · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1291/L2-SIMPL-1673/Epic-SIMPL-19151/Story-SIMPL-21608/README.md">SIMPL-21608</a> <b>User story</b> · [UI] Applicant creates or resumes onboarding process after eIDAS login · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1291/L2-SIMPL-1673/Epic-SIMPL-19151/Story-SIMPL-22684/README.md">SIMPL-22684</a> <b>User story</b> · [UI] Applicant creates or resume onboarding process after Keycloak registration · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1291/L2-SIMPL-1673/Epic-SIMPL-19151/Story-SIMPL-22686/README.md">SIMPL-22686</a> <b>User story</b> · [API] Applicant registered with Keycloak creates an onboarding request · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1291/L2-SIMPL-1673/Epic-SIMPL-19151/Story-SIMPL-22924/README.md">SIMPL-22924</a> <b>User story</b> · [API][IMPROVEMENT] Applicant authenticated with eIDAS creates onboarding request without prefill checks · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1291/L2-SIMPL-1673/Epic-SIMPL-19151/Story-SIMPL-23296/README.md">SIMPL-23296</a> <b>User story</b> · [API] Authenticated applicant user retrieves their basic user information · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1291/L2-SIMPL-1673/Epic-SIMPL-19151/Story-SIMPL-23302/README.md">SIMPL-23302</a> <b>User story</b> · [UI] Remove applicant user information input fields in the onboarding creation form · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1291/L2-SIMPL-1673/Epic-SIMPL-19151/Story-SIMPL-23304/README.md">SIMPL-23304</a> <b>User story</b> · [UI] Deprecate the legacy onboarding request creation page · <i>Developed</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-1291/L2-SIMPL-1673/Epic-SIMPL-24291/README.md">SIMPL-24291</a> <b>Epic</b> · Applicant creates multiple onboarding requests</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1291/L2-SIMPL-1673/Epic-SIMPL-24291/Story-SIMPL-22676/README.md">SIMPL-22676</a> <b>User story</b> · [UI][IMPROVEMENT] Applicant to manage multiple onboarding requests · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1291/L2-SIMPL-1673/Epic-SIMPL-24291/Story-SIMPL-22677/README.md">SIMPL-22677</a> <b>User story</b> · [API][IMPROVEMENT] Applicant to manage multiple onboarding requests · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1291/L2-SIMPL-1673/Epic-SIMPL-24291/Story-SIMPL-24267/README.md">SIMPL-24267</a> <b>User story</b> · [API] [IMPROVEMENT] Enable the search by organisation name in the list of onboarding requests · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1291/L2-SIMPL-1673/Epic-SIMPL-24291/Story-SIMPL-24268/README.md">SIMPL-24268</a> <b>User story</b> · [UI][IMPROVEMENT] Notary sees the organisation name in the onboarding request list and details page · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1291/L2-SIMPL-1673/Epic-SIMPL-24291/Story-SIMPL-24269/README.md">SIMPL-24269</a> <b>User story</b> · [IMPROVEMENT] Delete Applicant account only after final request rejection · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1291/L2-SIMPL-1673/Epic-SIMPL-24291/Story-SIMPL-24271/README.md">SIMPL-24271</a> <b>User story</b> · [UI][IMPROVEMENT] Avoid to prefill organisation name on onboarding creation page · <i>Developed</i></div>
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
