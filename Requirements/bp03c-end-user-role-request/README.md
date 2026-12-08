> **Simpl-Open requirements.** [Requirements index](../README.md) · [PBI Browser](../pbi-browser.md#pbi-browser) · [Traceability Tree](../pbi-browser.md#traceability-tree)

<!--
key: SIMPL-19611
type: L0 Requirement
summary: BP03C - End-User Role Request
status: Defined
priority: Low
published: "Yes"
requirement_type: [Functional]
requirement_version: "1.0"
children: [SIMPL-19628]
created: 2025-10-16
updated: 2026-12-01
-->

# BP03C - End-User Role Request

> **Trace:** [Requirements](../README.md) › BP03C · SIMPL-19611 (L0)
>
> **L0 Requirement** · PUBLISHED IN WEB SITE: **Yes** · Requirement Type: **Functional**
>
> **See also:** [Business process description](business-process.md) · [Dynamic view](bp03c-dynamic-view.md)

<!-- field: description -->
## Description

Link BP03C: BP03C - End-User Role Request - SIMPL - Confluence

---

<!-- field: linked_page -->
## BP03C - End-User Role Request

##### Summary Of Changes

- This is a new proposed version of (DEPRECATED) BP03B &ndash; Onboarding of a new data space Participant - End-User
- Similar to BP03A, where the participant completes the onboarding steps only once, this updated version of BP03B focuses exclusively on the actions required from an end user upon their first access to the agent.
- Identity provider configuration steps on the old version of the BP (BP03B.01 Connect to identity provider, BP03B.02 Verify identity provider connection, BP03B.03 Remediate issues)
have been squashed in a unique "BP03B.02 Configure Identity Provider Federation" and moved to the newly created BP03B - Participant User and Roles Configuration, whose goal is to collects the configuration steps that are prerequisites for BP03C.

##### Overview

![WIP - BP03C - High Level - End-User Role Request](media/BP03C__WIP-BP03C-High-Level-End-User-Role-Request.bmp){width=200}

This Business Process (BP) covers the procedure for requesting roles by End-Users of Simpl-Open. This BP applies in the following situations:

- When a federated user logs in for the first time without any assigned roles, the only permitted action will be to request one or more roles
- When a local user identifies the need to request additional roles

If a user is created with pre-assigned roles, or if federation is configured to automatically map organisational roles to Simpl roles, the user will be fully operational without the need to request a role through this BP.

It includes the following main steps:

- **Request role:** End-User creates and submits the role request to the Participant's Tier 1 User and Roles Manager
- **Review role request:** Participant's Tier 1 User and Roles Manager reviews the submitted role request

##### Actors

The actor involved in this business process is referred to as the Participant, and can correspond to an _End-User_ or _Representative_ of the:

- _Consumer_
- _Provider_
- _Governance Authority_

##### Assumptions

The following assumptions are made:

- The _Participant_ has installed the Simpl-Open agent, and default users and roles are available for usage.

##### Prerequisites

The following prerequisites must be fulfilled:

- **Governance Authority Agent configured and ready for operations:** The _Governance Authority_ has defined the onboarding procedure and identity attributes relevant for the data space (Business Process 2).
- **Participant's User and Roles configured:** The _Participant's Agent_ has been configured, Participant's Agent User and Roles module is configured, and Tier 1 users can start logging in to perform operations within the Agent (Business Process 3B)

##### Details

The following shows the detailed business process diagram and gives the step descriptions.

![WIP - BP03C - Detailed Level - End-User Role Request](media/BP03C__WIP-BP03C-Detailed-Level-End-User-Role-Request.bmp){width=600}

**Trigger onboarding of a new data space Participant End-User**

The _Participant's End-User_ logs into Simpl-Open and initiates the preparation and submission of the individual onboarding request.

**BP03C.01 Request Role**

The _Participant's End-User_ prepares the role request by filling out the form, providing all the requested information specifying the roles they are requesting. The request is then submitted for review.

**BP03C.02 Review Role Request**

The _Participant's Tier 1 User Roles Manager_ reviews the submitted role request. During the review, the _Participant's Tier 1 User Roles Manager_ checks whether the requested role matches the user’s declared responsibilities and validates that the role request does not exceed the appropriate access scope, in accordance with the principle of least privilege. As an outcome of this step, the _Participant's User Role Manager_ can either approve or reject the role request depending on the scenarios:

- Approve the role request by assigning the role (or a different role than the one requested if the user selected a role that is not applicable) to the end user.
- Reject the role request (e.g. rejection can happen when user is not allowed to use Simpl-Open or the user requests a role that is not applicable)

**BP03C.03 Notify Role Request Rejected**

The end user is notified that their role request has been rejected.

**BP03C.04 Notify Role Request Accepted**

The end user is notified that their role request has been approved and is informed of the assigned role.

**Outcome**

- **End-User requested roles assigned:** the _End User's_ requested roles have been assigned due to role request acceptance
- **End-User requested roles not assigned:** the _End User's_ requested roles have not been assigned due to the role request rejection

---

<!-- field: relations -->
## Relations

**Children**

- 🔗 [SIMPL-19628 - Access Control - End-Users Role Request](L1-SIMPL-19628/README.md) (L1 Requirement)

## What this folder holds

The L0 item [SIMPL-19611](README.md) stands for the business process. Under it is 1 high-level requirement (L1), each with its detailed requirements (L2), the Epics that deliver them and the user stories that build them. In total **31 items:** 1 L0, 1 L1, 4 L2, 4 Epic, 21 User story.

| L1 | High-level requirement | Items under it |
| --- | --- | --- |
| [SIMPL-19628](L1-SIMPL-19628/README.md) | Access Control - End-Users Role Request | 29 |

## Tree

Every item, with its level and title. Expand an item to see what is under it. User stories also show how far their development is: Planned, In development or Developed.

<details open>
<summary><a href="README.md">SIMPL-19611</a> <b>L0</b> · BP03C - End-User Role Request</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-19628/README.md">SIMPL-19628</a> <b>L1</b> · Access Control - End-Users Role Request</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-19628/L2-SIMPL-19541/README.md">SIMPL-19541</a> <b>L2</b> · End-User Role Request</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-19628/L2-SIMPL-19541/Epic-SIMPL-6274/README.md">SIMPL-6274</a> <b>Epic</b> · Participant end user requests role assignment</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-19628/L2-SIMPL-19541/Epic-SIMPL-6274/Story-SIMPL-20561/README.md">SIMPL-20561</a> <b>User story</b> · [API] Participant end user creates a role request · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-19628/L2-SIMPL-19541/Epic-SIMPL-6274/Story-SIMPL-20562/README.md">SIMPL-20562</a> <b>User story</b> · [API] Participant retrieves the list of role requests submitted by the end user · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-19628/L2-SIMPL-19541/Epic-SIMPL-6274/Story-SIMPL-20563/README.md">SIMPL-20563</a> <b>User story</b> · [API] Participant end user cancels a role request they opened · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-19628/L2-SIMPL-19541/Epic-SIMPL-6274/Story-SIMPL-20635/README.md">SIMPL-20635</a> <b>User story</b> · [API] Authenticated user retrieves their basic user information · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-19628/L2-SIMPL-19541/Epic-SIMPL-6274/Story-SIMPL-21474/README.md">SIMPL-21474</a> <b>User story</b> · [UI] Participant end user views the My Profile section in the Participant's agent · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-19628/L2-SIMPL-19541/Epic-SIMPL-6274/Story-SIMPL-21475/README.md">SIMPL-21475</a> <b>User story</b> · [UI] Participant end user views the detail of a submitted role request · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-19628/L2-SIMPL-19541/Epic-SIMPL-6274/Story-SIMPL-21476/README.md">SIMPL-21476</a> <b>User story</b> · [UI] Participant end user creates a role request · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-19628/L2-SIMPL-19541/Epic-SIMPL-6274/Story-SIMPL-21477/README.md">SIMPL-21477</a> <b>User story</b> · [UI] Participant end user cancels an open role request · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-19628/L2-SIMPL-19541/Epic-SIMPL-6274/Story-SIMPL-21478/README.md">SIMPL-21478</a> <b>User story</b> · [UI] Federated end user views the Welcome Page in the Participant's agent · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-19628/L2-SIMPL-19541/Epic-SIMPL-6274/Story-SIMPL-21678/README.md">SIMPL-21678</a> <b>User story</b> · [UI] [IMPROVEMENT] SIMPL_USER role pre-selected in the create role request page in the Participant's Agent · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-19628/L2-SIMPL-19541/Epic-SIMPL-6274/Story-SIMPL-23114/README.md">SIMPL-23114</a> <b>User story</b> · [API] [IMPROVEMENT] Participant end user creates a role request · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-19628/L2-SIMPL-19541/Epic-SIMPL-6274/Story-SIMPL-23115/README.md">SIMPL-23115</a> <b>User story</b> · [UI] [IMPROVEMENT] Participant end user creates a role request · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-19628/L2-SIMPL-19793/README.md">SIMPL-19793</a> <b>L2</b> · End User Role Request Review</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-19628/L2-SIMPL-19793/Epic-SIMPL-6323/README.md">SIMPL-6323</a> <b>Epic</b> · Dataspace Participant - Handling end user's role requests</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-19628/L2-SIMPL-19793/Epic-SIMPL-6323/Story-SIMPL-20558/README.md">SIMPL-20558</a> <b>User story</b> · [API] Participant retrieves the list of end users role requests · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-19628/L2-SIMPL-19793/Epic-SIMPL-6323/Story-SIMPL-20559/README.md">SIMPL-20559</a> <b>User story</b> · [API] Participant retrieves a role request of an end user · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-19628/L2-SIMPL-19793/Epic-SIMPL-6323/Story-SIMPL-20560/README.md">SIMPL-20560</a> <b>User story</b> · [API] Participant processes a role request of an end user during review · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-19628/L2-SIMPL-19793/Epic-SIMPL-6323/Story-SIMPL-21472/README.md">SIMPL-21472</a> <b>User story</b> · [UI] Participant Tier 1 User Roles manager views role requests · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-19628/L2-SIMPL-19793/Epic-SIMPL-6323/Story-SIMPL-21473/README.md">SIMPL-21473</a> <b>User story</b> · [UI] Participant Tier 1 User Roles manager reviews role requests · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-19628/L2-SIMPL-19793/Epic-SIMPL-6323/Story-SIMPL-21480/README.md">SIMPL-21480</a> <b>User story</b> · [UI] Participant Tier 1 User Roles manager views the detail of a role requests · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-19628/L2-SIMPL-19793/Epic-SIMPL-6323/Story-SIMPL-21683/README.md">SIMPL-21683</a> <b>User story</b> · [UI] [IMPROVEMENT] SIMPL_USER role pre-selected in the role request review page in the Participant's Agent · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-19628/L2-SIMPL-19794/README.md">SIMPL-19794</a> <b>L2</b> · Role request review notifications</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-19628/L2-SIMPL-19794/Epic-SIMPL-19796/README.md">SIMPL-19796</a> <b>Epic</b> · Dataspace Participant -  Monitoring and notifying of role request review</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-19628/L2-SIMPL-19794/Epic-SIMPL-19796/Story-SIMPL-21841/README.md">SIMPL-21841</a> <b>User story</b> · End user notified when a role request is reviewed · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-19628/L2-SIMPL-19885/README.md">SIMPL-19885</a> <b>L2</b> · Role request submission notifications</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-19628/L2-SIMPL-19885/Epic-SIMPL-19795/README.md">SIMPL-19795</a> <b>Epic</b> · Dataspace Participant - Monitoring and notifying of new end-user role requests</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-19628/L2-SIMPL-19885/Epic-SIMPL-19795/Story-SIMPL-21833/README.md">SIMPL-21833</a> <b>User story</b> · Reviewers notified when a role request is submitted · <i>Developed</i></div>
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
