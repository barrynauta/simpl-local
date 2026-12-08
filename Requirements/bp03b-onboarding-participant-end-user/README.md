> **Simpl-Open requirements.** [Requirements index](../README.md) · [PBI Browser](../pbi-browser.md#pbi-browser) · [Traceability Tree](../pbi-browser.md#traceability-tree)

<!--
key: SIMPL-10766
type: L0 Requirement
summary: "BP03B – Onboarding of a New Dataspace - Participant End-User"
status: Defined
priority: Low
impact_on: Business
published: "Yes"
requirement_type: [Functional]
requirement_version: "1.0"
children: [SIMPL-1274, SIMPL-1281, SIMPL-1290, SIMPL-6116]
created: 2025-02-26
updated: 2026-12-01
-->

# BP03B – Onboarding of a New Dataspace - Participant End-User

> **Trace:** [Requirements](../README.md) › BP03B · SIMPL-10766 (L0)
>
> **L0 Requirement** · PUBLISHED IN WEB SITE: **Yes** · Requirement Type: **Functional** · Impact on: **Business**
>
> **See also:** [Business process description](business-process.md) · [Dynamic view](bp03b-dynamic-view.md)

<!-- field: description -->
## Description

Link BP03B: BP03B – Onboarding of a new data space Participant - End-User - SIMPL - Confluence

---

<!-- field: linked_page -->
## (DEPRECATED) BP03B – Onboarding of a new data space Participant - End-User

Deprecation warning

The following version of the Business Process will be deprecated and replaced by BP03B - Participant User and Roles Configuration

Status: ON HOLD

- Summary of changes
- Overview
- Actors
- Assumptions
- Prerequisites
- Details

#### Summary of changes

| Change ID | Change | Impact | Status |
| --- | --- | --- | --- |
| C1 | The Participant in this business process can refer to a Consumer, Provider or Governance Authority \*Changes are indicated in green | • Overview: Clarified that the Participant can refer to a Consumer, Provider or Governance Authority. • Actors: Governance Authority added. • Prerequisites: Condition for prerequisites added with specifics per actor type. • Detailed diagram: Condition for prerequisites added with specifics per actor type. | IN REVIEW |

#### Overview

![BP03B - High Level - Onboarding of a New Dataspace - Participant End-User](media/BP03B__High-Level-Onboarding-of-a-New-Dataspace-Participant-End-User.jpg)

This business process covers the onboarding process for a new _Participant End-User_. The Participant can either refer to a _Governance Authority, Consumer or Provider_. In the case of a Governance Authority, the Simpl-Open Agent must be installed and ready to operate before the _Participant End-User_ can participate (Business Process 2). In the case of a Consumer or Provider, the _Participant_ must be successfully onboarded into the data space before the _Participant End-User_ can participate (Business Process 3A).

It includes the following main steps:

- **Connect to identity provider:** For onboarding the _Participant End-User, the Participant_ must link its local preferred authentication mechanism to the identity provider of the Simpl-Open agent. This allows the _Participant_ to assign their users one ore more roles enabling the access to the Simpl-Open Agent functionality.
- **Assign and map roles/End-Users:** The _Participant_ assigns data space user roles by mapping them with roles retrieved from the local preferred authentication mechanism. This ensures that each _End-User_ has the appropriate access and permissions within the data space.

#### Actors

The following actors are involved:

- _Participant_

The actor involved in this business process is referred to as the Participant, and can corresponds to a _End-User_ or _Representative_ of the:

- _Consumer_
- _Provider_
- _Governance Authority_

#### Assumptions

The following assumptions are made:

- The _Participant_ already has an existing authentication mechanism and intends to use it to verify access of thei_r End-Users_ into the Simpl-Open Agent.
- Local preferred authentication mechanism: The _Participant_ must have a local preferred authentication mechanism available to use for verification of the _Participant End-User_ identity.
- Data space list of available roles: The _Governance Authority_ should share a copy of the list of predefined roles that can be used within the data space. The provision of this list is necessary for the _Participant_ to map the internal role directory to the available data space roles of the identity provider that is provided by the _Governance Authority_.

#### Prerequisites

The following prerequisites must be fulfilled:

- **Governance Authority Agent is installed and configured (Business Process 2):**

    - The Governance Authority has installed the Simpl-Open Agent and default identity attributes.
    - The _Governance Authority_ has defined the onboarding procedure and identity attributes relevant for the data space.

In case the Participant corresponds to a _Consumer_ or _Provider_:

- **Participant Onboarded:** The _Participant_ has successfully completed the onboarding process (Business Process 3A).

#### Details

The following shows the detailed business process diagram and gives the step descriptions.

![BP03B - Detailed Level - Onboarding of a New Dataspace - Participant End-User](media/BP03B__Detailed-Level-Onboarding-of-a-New-Dataspace-Participant-End-User.bmp){width=526}

**Trigger onboarding of a new data space Participant End-User**

The _Participant_ initiates the preparation and submission of the onboarding request.

**BP03B.01 Connect to identity provider**

The _Participant_ initiates and connects its preferred authentication mechanism with the identity provider of the _Participant_ Simpl-Agent.

**BP03B.02 Verify identity provider connection**

The _Participant_ verifies whether the local preferred authentication mechanism has successfully connected with the identity provider. As an outcome of this step:

- If the identity provider connection passed the verification check, then the process moves to step BP03B.04.
- If the identity provider connection fails the verification check, then the process moves to step BP03B.03.

**BP03B.03 Remediate issues**

The _Participant_ is offered the opportunity to correct issues or deficiencies identified during the verification process. After the corrections are made the applicant can return to step BP03B.02 to retry the identity provider connection.

**BP03B.04 Assign and map roles/End-Users**

The _Participant_ assigns data space user roles by mapping them with roles retrieved from the local preferred authentication mechanism. This ensures that each _End-User_ has the appropriate access and permissions within the data space.

**Outcomes**

- **End-User access enabled:** The _End-User_ can access the _Participant_ agent and is authorised to perform actions based on their role. This enables the _End-User_ to access the data space and act on behalf of the _Participant._

---

<!-- field: relations -->
## Relations

**Children**

- 🔗 [SIMPL-1274 - Access control - end users to agent](L1-SIMPL-1274/README.md) (L1 Requirement)
- 🔗 [SIMPL-1281 - Federated authentication](L1-SIMPL-1281/README.md) (L1 Requirement)
- 🔗 [SIMPL-1290 - Manage users and permissions](L1-SIMPL-1290/README.md) (L1 Requirement)
- 🔗 [SIMPL-6116 - Access control - roles management](L1-SIMPL-6116/README.md) (L1 Requirement)

## What this folder holds

This page is the L0 item SIMPL-10766, which stands for the business process. Under it are 4 high-level requirements (L1), each with its detailed requirements (L2), the Epics that deliver them and the user stories that build them. In total **96 items:** 1 L0, 4 L1, 5 L2, 7 Epic, 79 User story.

| L1 | High-level requirement | Items under it |
| --- | --- | --- |
| [SIMPL-1274](L1-SIMPL-1274/README.md) | Access control - end users to agent | 2 |
| [SIMPL-1281](L1-SIMPL-1281/README.md) | Federated authentication | 23 |
| [SIMPL-1290](L1-SIMPL-1290/README.md) | Manage users and permissions | 31 |
| [SIMPL-6116](L1-SIMPL-6116/README.md) | Access control - roles management | 35 |

## Tree

Every item, with its level and title. Expand an item to see what is under it. User stories also show how far their development is: Planned, In development or Developed.

<details open>
<summary><a href="README.md">SIMPL-10766</a> <b>L0</b> · BP03B – Onboarding of a New Dataspace - Participant End-User</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-1274/README.md">SIMPL-1274</a> <b>L1</b> · Access control - end users to agent</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1274/L2-SIMPL-1744/README.md">SIMPL-1744</a> <b>L2</b> · Ensure RBAC compliance</div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1274/L2-SIMPL-1748/README.md">SIMPL-1748</a> <b>L2</b> · End user authentication process - api</div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-1281/README.md">SIMPL-1281</a> <b>L1</b> · Federated authentication</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-1281/L2-SIMPL-1743/README.md">SIMPL-1743</a> <b>L2</b> · Identity provider federation initialisation</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-1281/L2-SIMPL-1743/Epic-SIMPL-19149/README.md">SIMPL-19149</a> <b>Epic</b> · Federate Simpl Tier1 Identity Provider with eIDAS eID</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1281/L2-SIMPL-1743/Epic-SIMPL-19149/Story-SIMPL-20244/README.md">SIMPL-20244</a> <b>User story</b> · [EIDAS] End-User selects citizen country when logging in via eIDAS · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1281/L2-SIMPL-1743/Epic-SIMPL-19149/Story-SIMPL-20245/README.md">SIMPL-20245</a> <b>User story</b> · End-User logs in into eIDAS demo node · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1281/L2-SIMPL-1743/Epic-SIMPL-19149/Story-SIMPL-20254/README.md">SIMPL-20254</a> <b>User story</b> · Configure Keycloak service provider federation with eIDAS demo node · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1281/L2-SIMPL-1743/Epic-SIMPL-19149/Story-SIMPL-22680/README.md">SIMPL-22680</a> <b>User story</b> · [EIDAS] Configure Keycloak service provider federation with eIDAS demo node by adding citizen country list · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1281/L2-SIMPL-1743/Epic-SIMPL-19149/Story-SIMPL-22682/README.md">SIMPL-22682</a> <b>User story</b> · [EIDAS] Enforce Terms and Conditions Acceptance Before Storing User Data from eIDAS Authentication · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1281/L2-SIMPL-1743/Epic-SIMPL-19149/Story-SIMPL-22683/README.md">SIMPL-22683</a> <b>User story</b> · [EIDAS] Specialized eIDAS Identity Providers for Natural and Legal Persons · <i>Developed</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-1281/L2-SIMPL-1743/Epic-SIMPL-27029/README.md">SIMPL-27029</a> <b>Epic</b> · Enable Tier1 authentication using Verifiable Credentials</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1281/L2-SIMPL-1743/Epic-SIMPL-27029/Story-SIMPL-28197/README.md">SIMPL-28197</a> <b>User story</b> · [SSI TIER 1] Configure Keycloak service provider federation with SSI Verifier Service · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1281/L2-SIMPL-1743/Epic-SIMPL-27029/Story-SIMPL-28204/README.md">SIMPL-28204</a> <b>User story</b> · [SSI TIER 1] End-User logs in using Verifiable Credentials · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1281/L2-SIMPL-1743/Epic-SIMPL-27029/Story-SIMPL-30024/README.md">SIMPL-30024</a> <b>User story</b> · [UI] Participant configures a new trusted issuer and VC for Tier 1 SSI Authentication · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1281/L2-SIMPL-1743/Epic-SIMPL-27029/Story-SIMPL-30031/README.md">SIMPL-30031</a> <b>User story</b> · [UI] Participant lists trusted issuers for Tier 1 SSI Authentication · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1281/L2-SIMPL-1743/Epic-SIMPL-27029/Story-SIMPL-30033/README.md">SIMPL-30033</a> <b>User story</b> · [UI] Participant updates a trusted issuer for Tier 1 SSI Authentication · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1281/L2-SIMPL-1743/Epic-SIMPL-27029/Story-SIMPL-30035/README.md">SIMPL-30035</a> <b>User story</b> · [UI] Participant views the details of a trusted issuer for Tier1 SSI Authentication · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1281/L2-SIMPL-1743/Epic-SIMPL-27029/Story-SIMPL-30086/README.md">SIMPL-30086</a> <b>User story</b> · [API] Store the trusted issuer configuration for accepted VCs · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1281/L2-SIMPL-1743/Epic-SIMPL-27029/Story-SIMPL-30088/README.md">SIMPL-30088</a> <b>User story</b> · [API] Update the trusted issuer configuration for accepted VCs · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1281/L2-SIMPL-1743/Epic-SIMPL-27029/Story-SIMPL-30091/README.md">SIMPL-30091</a> <b>User story</b> · [API] Delete a trusted issuer configuration for accepted VCs · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1281/L2-SIMPL-1743/Epic-SIMPL-27029/Story-SIMPL-30092/README.md">SIMPL-30092</a> <b>User story</b> · [API] Update the status of a trusted issuer configuration for accepted VCs · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1281/L2-SIMPL-1743/Epic-SIMPL-27029/Story-SIMPL-30094/README.md">SIMPL-30094</a> <b>User story</b> · [API] View the details of a trusted issuer configuration for accepted VCs · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1281/L2-SIMPL-1743/Epic-SIMPL-27029/Story-SIMPL-30103/README.md">SIMPL-30103</a> <b>User story</b> · [API] View the list of a trusted issuer configurations for accepted VCs · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1281/L2-SIMPL-1743/Epic-SIMPL-27029/Story-SIMPL-30104/README.md">SIMPL-30104</a> <b>User story</b> · [API] View the configured Verifier Service on the Participant Agent · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1281/L2-SIMPL-1743/Epic-SIMPL-27029/Story-SIMPL-30319/README.md">SIMPL-30319</a> <b>User story</b> · [IMPROVEMENT][SSI TIER 1] Keycloak service provider federation with SSI Verifier Service can loads the configuration from user-roles · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-1290/README.md">SIMPL-1290</a> <b>L1</b> · Manage users and permissions</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-1290/L2-SIMPL-1689/README.md">SIMPL-1689</a> <b>L2</b> · Users and roles configuration</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-1290/L2-SIMPL-1689/Epic-SIMPL-2269/README.md">SIMPL-2269</a> <b>Epic</b> · Dataspace Participant - assigning roles to end users</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1290/L2-SIMPL-1689/Epic-SIMPL-2269/Story-SIMPL-19921/README.md">SIMPL-19921</a> <b>User story</b> · [API] Participant updates the list of roles assigned to a user · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1290/L2-SIMPL-1689/Epic-SIMPL-2269/Story-SIMPL-21661/README.md">SIMPL-21661</a> <b>User story</b> · [API] [IMPROVEMENT] Enforce SIMPL_USER role in new role request in the Participant's Agent · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1290/L2-SIMPL-1689/Epic-SIMPL-2269/Story-SIMPL-21665/README.md">SIMPL-21665</a> <b>User story</b> · [API] [IMPROVEMENT] Default role assigned with approval of role requests in the Participant's Agent · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1290/L2-SIMPL-1689/Epic-SIMPL-2269/Story-SIMPL-21676/README.md">SIMPL-21676</a> <b>User story</b> · [API] [IMPROVEMENT] Default role is used in RBAC policies in the Participant's Agent · <i>Developed</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-1290/L2-SIMPL-1689/Epic-SIMPL-2408/README.md">SIMPL-2408</a> <b>Epic</b> · Dataspace Participant - Retrieve end user assigned roles and identity attributes</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1290/L2-SIMPL-1689/Epic-SIMPL-2408/Story-SIMPL-19920/README.md">SIMPL-19920</a> <b>User story</b> · [API] [IMPROVEMENT] Participant retrieves the list of roles assigned to the specified user · <i>Developed</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-1290/L2-SIMPL-1689/Epic-SIMPL-19579/README.md">SIMPL-19579</a> <b>Epic</b> · End users management</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1290/L2-SIMPL-1689/Epic-SIMPL-19579/Story-SIMPL-3992/README.md">SIMPL-3992</a> <b>User story</b> · Management API for Agent Users · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1290/L2-SIMPL-1689/Epic-SIMPL-19579/Story-SIMPL-4512/README.md">SIMPL-4512</a> <b>User story</b> · [UI] Agent users information page · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1290/L2-SIMPL-1689/Epic-SIMPL-19579/Story-SIMPL-4513/README.md">SIMPL-4513</a> <b>User story</b> · [UI] Agent users information page - filtering · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1290/L2-SIMPL-1689/Epic-SIMPL-19579/Story-SIMPL-4514/README.md">SIMPL-4514</a> <b>User story</b> · [UI] Agent users information page - ordering · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1290/L2-SIMPL-1689/Epic-SIMPL-19579/Story-SIMPL-5413/README.md">SIMPL-5413</a> <b>User story</b> · [UI] Users information page - creating a new user · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1290/L2-SIMPL-1689/Epic-SIMPL-19579/Story-SIMPL-5418/README.md">SIMPL-5418</a> <b>User story</b> · [UI] Users creation page · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1290/L2-SIMPL-1689/Epic-SIMPL-19579/Story-SIMPL-5433/README.md">SIMPL-5433</a> <b>User story</b> · [UI][IMPROVEMENT] Agent users information page - displaying roles for each user · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1290/L2-SIMPL-1689/Epic-SIMPL-19579/Story-SIMPL-10085/README.md">SIMPL-10085</a> <b>User story</b> · [API] Disable/Enable user for accessing agent APIs · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1290/L2-SIMPL-1689/Epic-SIMPL-19579/Story-SIMPL-19915/README.md">SIMPL-19915</a> <b>User story</b> · [API] [IMPROVEMENT] Participant retrieves the list of Participant's Agent users · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1290/L2-SIMPL-1689/Epic-SIMPL-19579/Story-SIMPL-19916/README.md">SIMPL-19916</a> <b>User story</b> · [API] [IMPROVEMENT] Participant creates new user in the Participant's Agent · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1290/L2-SIMPL-1689/Epic-SIMPL-19579/Story-SIMPL-19917/README.md">SIMPL-19917</a> <b>User story</b> · [API] [IMPROVEMENT] Participant retrieves a user of the Participant's Agent · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1290/L2-SIMPL-1689/Epic-SIMPL-19579/Story-SIMPL-19918/README.md">SIMPL-19918</a> <b>User story</b> · [API] [IMPROVEMENT] Participant updates a user of the Participant's Agent · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1290/L2-SIMPL-1689/Epic-SIMPL-19579/Story-SIMPL-19919/README.md">SIMPL-19919</a> <b>User story</b> · [API] [IMPROVEMENT] Participant deletes a user of the Participant's Agent · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1290/L2-SIMPL-1689/Epic-SIMPL-19579/Story-SIMPL-19922/README.md">SIMPL-19922</a> <b>User story</b> · [API] Participant changes the user status · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1290/L2-SIMPL-1689/Epic-SIMPL-19579/Story-SIMPL-20362/README.md">SIMPL-20362</a> <b>User story</b> · [UI] [IMPROVEMENT] User Management page · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1290/L2-SIMPL-1689/Epic-SIMPL-19579/Story-SIMPL-20363/README.md">SIMPL-20363</a> <b>User story</b> · [UI] Participant updates a user of the Participant's Agent · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1290/L2-SIMPL-1689/Epic-SIMPL-19579/Story-SIMPL-20364/README.md">SIMPL-20364</a> <b>User story</b> · [UI] Participant deletes a user of the Participant's Agent · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1290/L2-SIMPL-1689/Epic-SIMPL-19579/Story-SIMPL-21589/README.md">SIMPL-21589</a> <b>User story</b> · [UI] [IMPROVEMENT] Participant changes the user status · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1290/L2-SIMPL-1689/Epic-SIMPL-19579/Story-SIMPL-21662/README.md">SIMPL-21662</a> <b>User story</b> · [API] [IMPROVEMENT] Default role assigned to new end users in the Participant's Agent · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1290/L2-SIMPL-1689/Epic-SIMPL-19579/Story-SIMPL-21663/README.md">SIMPL-21663</a> <b>User story</b> · [API] [IMPROVEMENT] Default role assigned on updating existing end users in the Participant's Agent · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1290/L2-SIMPL-1689/Epic-SIMPL-19579/Story-SIMPL-21681/README.md">SIMPL-21681</a> <b>User story</b> · [UI] [IMPROVEMENT] SIMPL_USER role pre-selected in the create end user page in the Participant's Agent · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1290/L2-SIMPL-1689/Epic-SIMPL-19579/Story-SIMPL-21682/README.md">SIMPL-21682</a> <b>User story</b> · [UI] [IMPROVEMENT] SIMPL_USER role pre-selected in the update end user page in the Participant's Agent · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-6116/README.md">SIMPL-6116</a> <b>L1</b> · Access control - roles management</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-6116/L2-SIMPL-1745/README.md">SIMPL-1745</a> <b>L2</b> · Roles management operations</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-6116/L2-SIMPL-1745/Epic-SIMPL-19575/README.md">SIMPL-19575</a> <b>Epic</b> · Dataspace Participant - Roles management</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-6116/L2-SIMPL-1745/Epic-SIMPL-19575/Story-SIMPL-3991/README.md">SIMPL-3991</a> <b>User story</b> · Management API for Tier1 roles · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-6116/L2-SIMPL-1745/Epic-SIMPL-19575/Story-SIMPL-4504/README.md">SIMPL-4504</a> <b>User story</b> · [UI] Agent roles information page · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-6116/L2-SIMPL-1745/Epic-SIMPL-19575/Story-SIMPL-4510/README.md">SIMPL-4510</a> <b>User story</b> · [UI] Agent roles information page - filtering · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-6116/L2-SIMPL-1745/Epic-SIMPL-19575/Story-SIMPL-4511/README.md">SIMPL-4511</a> <b>User story</b> · [UI] Agent roles information page - ordering · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-6116/L2-SIMPL-1745/Epic-SIMPL-19575/Story-SIMPL-19892/README.md">SIMPL-19892</a> <b>User story</b> · [API] [IMPROVEMENT] Participant retrieves the list of Participant's Agent roles · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-6116/L2-SIMPL-1745/Epic-SIMPL-19575/Story-SIMPL-19893/README.md">SIMPL-19893</a> <b>User story</b> · [API] [IMPROVEMENT] Participant creates new role in the Participant's Agent · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-6116/L2-SIMPL-1745/Epic-SIMPL-19575/Story-SIMPL-19894/README.md">SIMPL-19894</a> <b>User story</b> · [API] [IMPROVEMENT] Participant retrieves a role of the Participant's Agent · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-6116/L2-SIMPL-1745/Epic-SIMPL-19575/Story-SIMPL-19895/README.md">SIMPL-19895</a> <b>User story</b> · [API] [IMPROVEMENT] Participant deletes a role of the Participant's Agent · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-6116/L2-SIMPL-1745/Epic-SIMPL-19575/Story-SIMPL-19897/README.md">SIMPL-19897</a> <b>User story</b> · [API] [IMPROVEMENT] Participant updates a role of the Participant's Agent · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-6116/L2-SIMPL-1745/Epic-SIMPL-19575/Story-SIMPL-20354/README.md">SIMPL-20354</a> <b>User story</b> · [UI] [IMPROVEMENT] Update Role Management table columns · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-6116/L2-SIMPL-1745/Epic-SIMPL-19575/Story-SIMPL-20355/README.md">SIMPL-20355</a> <b>User story</b> · [UI] Participant creates new role in the Participant's Agent · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-6116/L2-SIMPL-1745/Epic-SIMPL-19575/Story-SIMPL-20358/README.md">SIMPL-20358</a> <b>User story</b> · [UI] Participant updates a role of the Participant's Agent · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-6116/L2-SIMPL-1745/Epic-SIMPL-19575/Story-SIMPL-20360/README.md">SIMPL-20360</a> <b>User story</b> · [UI] Participant deletes a role of the Participant's Agent · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-6116/L2-SIMPL-1745/Epic-SIMPL-19575/Story-SIMPL-21598/README.md">SIMPL-21598</a> <b>User story</b> · [API] [IMPROVEMENT] Participant enables or disables a role · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-6116/L2-SIMPL-1745/Epic-SIMPL-19575/Story-SIMPL-21601/README.md">SIMPL-21601</a> <b>User story</b> · [API] [IMPROVEMENT] Participant specifies the role name · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-6116/L2-SIMPL-1745/Epic-SIMPL-19575/Story-SIMPL-21605/README.md">SIMPL-21605</a> <b>User story</b> · [API] [IMPROVEMENT] Participant manages built-in roles · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-6116/L2-SIMPL-1745/Epic-SIMPL-19575/Story-SIMPL-21606/README.md">SIMPL-21606</a> <b>User story</b> · [UI] [IMPROVEMENT] Update Role Management table columns · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-6116/L2-SIMPL-1745/Epic-SIMPL-19575/Story-SIMPL-21607/README.md">SIMPL-21607</a> <b>User story</b> · [UI] [IMPROVEMENT] Participant enables or disables a role in the Participant's Agent · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-6116/L2-SIMPL-1745/Epic-SIMPL-19575/Story-SIMPL-23057/README.md">SIMPL-23057</a> <b>User story</b> · [API] [IMPROVEMENT] Participant retrieves the list of Participant's Agent roles · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-6116/L2-SIMPL-1745/Epic-SIMPL-19575/Story-SIMPL-23900/README.md">SIMPL-23900</a> <b>User story</b> · [IMPROVEMENT] [UI] Participant updates a role of the Participant's Agent · <i>Developed</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-6116/L2-SIMPL-1745/Epic-SIMPL-19583/README.md">SIMPL-19583</a> <b>Epic</b> · Dataspace Participant - Identity attributes assignment to roles</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-6116/L2-SIMPL-1745/Epic-SIMPL-19583/Story-SIMPL-721/README.md">SIMPL-721</a> <b>User story</b> · API to copy Identity Attributes assigned to a local role to another local role · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-6116/L2-SIMPL-1745/Epic-SIMPL-19583/Story-SIMPL-722/README.md">SIMPL-722</a> <b>User story</b> · API to remove identity attributes assignment to local roles · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-6116/L2-SIMPL-1745/Epic-SIMPL-19583/Story-SIMPL-774/README.md">SIMPL-774</a> <b>User story</b> · API for assign Identity Attributes to Roles · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-6116/L2-SIMPL-1745/Epic-SIMPL-19583/Story-SIMPL-3909/README.md">SIMPL-3909</a> <b>User story</b> · [UI] Identity Attributes local copy information page · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-6116/L2-SIMPL-1745/Epic-SIMPL-19583/Story-SIMPL-4508/README.md">SIMPL-4508</a> <b>User story</b> · [UI] Identity Attributes local copy information page - filtering · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-6116/L2-SIMPL-1745/Epic-SIMPL-19583/Story-SIMPL-4509/README.md">SIMPL-4509</a> <b>User story</b> · [UI] Identity Attributes local copy information page - ordering · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-6116/L2-SIMPL-1745/Epic-SIMPL-19583/Story-SIMPL-6764/README.md">SIMPL-6764</a> <b>User story</b> · [UI] Agent role detail page · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-6116/L2-SIMPL-1745/Epic-SIMPL-19583/Story-SIMPL-6765/README.md">SIMPL-6765</a> <b>User story</b> · [UI] Editing assignment between roles and local identity attributes local copy · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-6116/L2-SIMPL-1745/Epic-SIMPL-19583/Story-SIMPL-17307/README.md">SIMPL-17307</a> <b>User story</b> · [API] Participant retrieves the list of dataspace identity attributes · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-6116/L2-SIMPL-1745/Epic-SIMPL-19583/Story-SIMPL-17960/README.md">SIMPL-17960</a> <b>User story</b> · [UI][REFACTOR] Identity Attributes local copy information page · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-6116/L2-SIMPL-1745/Epic-SIMPL-19583/Story-SIMPL-19899/README.md">SIMPL-19899</a> <b>User story</b> · [API] [IMPROVEMENT] Participant retrieves the list of identity attributes assigned to the role · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-6116/L2-SIMPL-1745/Epic-SIMPL-19583/Story-SIMPL-19900/README.md">SIMPL-19900</a> <b>User story</b> · [API] [IMPROVEMENT] Participant updates the list of identity attributes assigned to a role · <i>Developed</i></div>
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
