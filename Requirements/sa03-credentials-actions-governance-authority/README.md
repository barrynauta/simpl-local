> **Simpl-Open requirements.** [Requirements index](../README.md) · [PBI Browser](../pbi-browser.md#pbi-browser) · [Traceability Tree](../pbi-browser.md#traceability-tree)

<!--
key: SIMPL-10778
type: L0 Requirement
summary: "SA03 – Credentials actions by the Governance Authority"
status: In Progress
priority: Low
impact_on: Business
published: "Yes"
requirement_type: [Functional]
requirement_version: "1.0"
children: [SIMPL-1292]
created: 2025-02-26
updated: 2026-12-01
-->

# SA03 – Credentials actions by the Governance Authority

> **Trace:** [Requirements](../README.md) › SA03 · SIMPL-10778 (L0)
>
> **L0 Requirement** · PUBLISHED IN WEB SITE: **Yes** · Requirement Type: **Functional** · Impact on: **Business**
>
> **See also:** [Business process description](business-process.md) · [Dynamic view](sa03-dynamic-view.md)

<!-- field: description -->
## Description

Link SA03: SA03 – Credentials actions by the Governance Authority - SIMPL - Confluence

---

<!-- field: linked_page -->
## SA03 – Credentials actions by the Governance Authority

##### Overview

The _Governance Authority_ is responsible for managing _Participant_ credentials within the data space. One of their operational tasks is to manage the credential lifecycle, ensuring that access rights remain aligned with regulatory and operational requirements (defined in Business Process 1 - Define the data space governance _)_.

To enable the tracing of the actions of the _Governance Authority_ representative performing them, the concept of "mandates" is introduced: these serve as the official approval that a specific credentials action can be taken by a _Governance Authority_ representative who has the specific role required for performing this action. The entire process for obtaining these mandates shall be supported by, for example, the use of a ticketing system, but every _Governance Authority_ is free to manage the workflow based on the rules they define internally.

Before the execution of any credential action (like revocation or suspension), careful consideration should be given to analysing the potential impact on ongoing agent-to-agent interactions within the data space, which varies depending on how the _Governance Authority_ manages these decision workflows (e.g., via ticketing system, paperwork, or other mechanisms). The outcome of these workflows is considered, in the scope of this business process, as an external decision procedure.

Once the mandate is defined and received, the possible actions related to credentials are:

###### Revoking

The credentials of the selected _Participant_ are revoked so that their actions inside the data space are blocked.

Once the _Participant_ credentials are revoked, the _Participant_ can no longer operate within the data space. This means that any data exchange, service consumption, or any other interaction requiring authentication within the data space will be blocked. The _Participant_ will remain in this non-operational state until the credentials are re-activated, or renewed if they would expire in the meantime.

###### Suspending

The credentials of the selected _Participant_ are on hold so that their actions requiring authentication are temporarily blocked.

Once the _Participant_ credentials are suspended, the _Participant_ can temporarily not operate within the data space. The _Participant_ will remain in this non-operational state until the credentials are re-activated, or renewed if they would expired in the meantime.

###### Re-activating

Suspended credentials of the selected _Participant_ are restored to full functionality, allowing the _Participant_ to operate in the data space with the same access rights and capabilities they had prior to the suspension.

Once the _Participant_ credentials are re-activated, the _Participant_ can start to operate within the data space, functioning like before the suspension of the credentials.

###### Renewing

The credentials of the selected _Participant_ are issued by the _Governance Authority_ so that a _Participant_ representative can take and upload them into the _Participant_ agent.

Once the _Governance Authority_ renews a _Participant's_ credentials, the _Participant_ whose credentials are renewed can manually upload the new credentials into their agent. If the _Governance Authority_ configures an automatic renewal process for a _Participant_, the upload process is performed automatically by the _Participant's_ agent.

###### Editing a Participant's identity attributes assignment

The identity attributes assigned to a _Participant_ are updated to reflect changes in their permissions or status within the data space.

Once the _Governance Authority_ updates a _Participant's_ identity attributes, the new assignment takes effect, influencing the _Participant's_ access rights and interactions within the data space.

##### Actors

The actors involved in this process are:

- _Governance Authority_ representatives with the role required to manage the credentials.
- _Participant_ representative with the role to administer agent-to-agent communication configurations.

##### Assumptions

The following assumptions are made:

- The _Governance Authority_ has defined the rules describing how the mandates trigger the process actions.
- The _Governance Authority_ has defined the role that enables performing credential actions, and the role is assigned to a _Governance Authority_ representative.
- The role of accessing _Participant_ management functionalities is assigned to a _Governance Authority_ representative.
- The _Participant_ whose credentials are the target of an action has been onboarded and, depending on the mandate, meets one of the following conditions:

    - Holds valid credentials, allowing for credential suspension.

    - Holds credentials that are valid, suspended, or revoked, allowing for credential renewal.

    - Holds suspended credentials, allowing for credential re-activation.

    - Holds credentials that are not yet revoked, allowing for credential revocation.

- There is a formal mandate (the result of a decision-making process managed and defined by the _Governance Authority_ outside of this process) to proceed with a particular action:

    - a mandate to revoke a _Participant's_ credentials will enable the revocation subprocess (SA03.01).
    - a mandate to suspend a _Participant's_ credentials will enable the suspension subprocess (SA03.02).
    - a mandate to re-activate a _Participant's_ credentials will enable the re-activation subprocess (SA03.03).
    - a mandate to edit a _Participant's_ assigned identity attributes will enable the edit of identity attributes subprocess (SA03.04).
    - a mandate to renew a _Participant's_ credentials will enable the credentials renewal subprocess (SA03.05).

##### Prerequisites

The following prerequisites must be fulfilled:

- **Data space is configured:** The Simpl-Open agent is installed and the Governance Authority is ready for operations (Business Process 2). The communication security settings are configured and the Governance Authority ID/Trust is configured (e.g. ensuring tier2 communication security and identity management between _Participants_) (BP02.01 - Configure ID/Trust security solution).
- **Provider onboarded:** One ore more _Providers_ must be successfully onboarded (Business Processes 3A).

##### Details

The following shows the detailed business process diagram and gives the step descriptions.

![image-2025-8-11_16-5-50](media/SA03__image-2025-8-11_16-5-50.png)

**Trigger Credential operation change**

The _Governance Authority_ representative initiates the specific action for which a mandate was received.

**SA03.01 Revoke the credential of a Participant**

The _Governance Authority_ representative identifies the _Participant_ whose credentials must be revoked and then revokes them so that their future actions using these credentials inside the data space are permanently blocked.

**SA03.02 Suspend the credential of a Participant**

The _Governance Authority_ representative identifies the _Participant_ whose credentials must be suspended and then suspends them so that their future actions inside the data space are temporarily blocked.

**SA03.03 Re-activate the credential of a Participant**

The _Governance Authority_ representative identifies the _Participant_ whose credentials had been suspended, but must be re-activated and then re-activate them so that their future actions inside the data space are restored as they were before the suspension.

**SA03.04 Edit assigned identity attributes of a Participant**

The _Governance Authority_ representative identifies the _Participant_ whose identity attributes have to be edited and then edit them so that the new assignment will take effect.

**SA03.05 Renew the credential of a Participant**

The _Governance Authority_ representative identifies the _Participant_ whose credentials must be renewed and then issues new credentials for the _Participant_ and makes it available to the _Participant_ to be installed.

**SA03.06 Upload a new credential**

The _Participant_ whose credentials are renewed uploads the issued credentials so that their future actions that require authentication inside the data space continue.

**Outcomes**

- **Credential action completed:** Depending on the scenario, following outcomes are achieved with the completion of the credential action:

    - The Governance Authority has revoked the credentials of a _Participant,_ and thereby permanently blocking all future actions with these credentials (SA03.01).
    - The Governance Authority has suspended the credentials of a _Participant,_ and thereby temporarily blocking all future actions with these credentials (SA03.02).
    - The Governance Authority has re-activated the credentials of a _Participant,_ and thereby restoring all future actions with these credentials as before the suspension (SA03.03).
    - The Governance Authority has edited the identity attributes of a _Participant_ (SA03.04).
    - The Governance Authority has renewed the credentials of a _Participant,_ and the _Participant_ has uploaded the new credentials, and thereby activating all future actions with these credentials (SA03.05 and SA03.06).

---

<!-- field: relations -->
## Relations

**Children**

- 🔗 [SIMPL-1292 - Participant management](L1-SIMPL-1292/README.md) (L1 Requirement)

## What this folder holds

The L0 item [SIMPL-10778](README.md) stands for the business process. Under it is 1 high-level requirement (L1), each with its detailed requirements (L2), the Epics that deliver them and the user stories that build them. In total **116 items:** 1 L0, 1 L1, 3 L2, 10 Epic, 101 User story.

| L1 | High-level requirement | Items under it |
| --- | --- | --- |
| [SIMPL-1292](L1-SIMPL-1292/README.md) | Participant management | 114 |

## Tree

Every item, with its level and title. Expand an item to see what is under it. User stories also show how far their development is: Planned, In development or Developed.

<details open>
<summary><a href="README.md">SIMPL-10778</a> <b>L0</b> · SA03 – Credentials actions by the Governance Authority</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-1292/README.md">SIMPL-1292</a> <b>L1</b> · Participant management</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-1292/L2-SIMPL-10572/README.md">SIMPL-10572</a> <b>L2</b> · Governance Authority - Credentials actions</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-1292/L2-SIMPL-10572/Epic-SIMPL-10592/README.md">SIMPL-10592</a> <b>Epic</b> · Dataspace Governance Authority - Actions on participant's credentials</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10572/Epic-SIMPL-10592/Story-SIMPL-3998/README.md">SIMPL-3998</a> <b>User story</b> · [API] Dataspace Governance Authority - revoking the participant access to dataspace · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10572/Epic-SIMPL-10592/Story-SIMPL-5589/README.md">SIMPL-5589</a> <b>User story</b> · [API] Dataspace Governance Authority - renew the participant credential · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10572/Epic-SIMPL-10592/Story-SIMPL-5590/README.md">SIMPL-5590</a> <b>User story</b> · [UI] Dataspace Governance Authority - revoking the participant access to dataspace · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10572/Epic-SIMPL-10592/Story-SIMPL-5593/README.md">SIMPL-5593</a> <b>User story</b> · [UI] Dataspace Governance Authority - participant detail page - renew the participant credentials · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10572/Epic-SIMPL-10592/Story-SIMPL-10516/README.md">SIMPL-10516</a> <b>User story</b> · [API] Dataspace Governance Authority - changing the participant credential status · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10572/Epic-SIMPL-10592/Story-SIMPL-10530/README.md">SIMPL-10530</a> <b>User story</b> · [UI] [IMPROVEMENT] Governance Authority cannot revoke the Participant's credentials being already revoked · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10572/Epic-SIMPL-10592/Story-SIMPL-10533/README.md">SIMPL-10533</a> <b>User story</b> · [UI] Dataspace Governance Authority - participants management page - suspending or reactivating the participant credentials · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10572/Epic-SIMPL-10592/Story-SIMPL-14422/README.md">SIMPL-14422</a> <b>User story</b> · [API] Dataspace Governance Authority submits or replace a participant certificate signing request · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10572/Epic-SIMPL-10592/Story-SIMPL-14440/README.md">SIMPL-14440</a> <b>User story</b> · [API] Dataspace Governance Authority issues a credential to a participant · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10572/Epic-SIMPL-10592/Story-SIMPL-14442/README.md">SIMPL-14442</a> <b>User story</b> · [API] Dataspace Governance Authority updates the status of a credential · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10572/Epic-SIMPL-10592/Story-SIMPL-14574/README.md">SIMPL-14574</a> <b>User story</b> · [UI] Dataspace Governance Authority manages CSR for a participant · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10572/Epic-SIMPL-10592/Story-SIMPL-14576/README.md">SIMPL-14576</a> <b>User story</b> · [UI] Dataspace Governance Authority views participant credentials · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10572/Epic-SIMPL-10592/Story-SIMPL-14582/README.md">SIMPL-14582</a> <b>User story</b> · [UI] Dataspace Governance Authority manages credentials from the table · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10572/Epic-SIMPL-10592/Story-SIMPL-14968/README.md">SIMPL-14968</a> <b>User story</b> · [API] Applicant submits or replace a certificate signing request · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10572/Epic-SIMPL-10592/Story-SIMPL-15670/README.md">SIMPL-15670</a> <b>User story</b> · [API][IMPROVEMENT]  Certificate Signing Request submission forbidden if participant has an active credential · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10572/Epic-SIMPL-10592/Story-SIMPL-17736/README.md">SIMPL-17736</a> <b>User story</b> · [API] Applicant requests issuance (and download) of their participant's credential · <i>Developed</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-1292/L2-SIMPL-10572/Epic-SIMPL-11873/README.md">SIMPL-11873</a> <b>Epic</b> · Dataspace Governance Authority - Credentials information on participants</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10572/Epic-SIMPL-11873/Story-SIMPL-1119/README.md">SIMPL-1119</a> <b>User story</b> · [UI] Governance Authority views participants management page · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10572/Epic-SIMPL-11873/Story-SIMPL-1120/README.md">SIMPL-1120</a> <b>User story</b> · [UI] Governance Authority filters participants list · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10572/Epic-SIMPL-11873/Story-SIMPL-1121/README.md">SIMPL-1121</a> <b>User story</b> · [UI] Governance Authority orders participants list · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10572/Epic-SIMPL-11873/Story-SIMPL-1122/README.md">SIMPL-1122</a> <b>User story</b> · [UI] Governance Authority views participant details · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10572/Epic-SIMPL-11873/Story-SIMPL-1123/README.md">SIMPL-1123</a> <b>User story</b> · [API] Governance Authority retrieves onboarded participants · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10572/Epic-SIMPL-11873/Story-SIMPL-2867/README.md">SIMPL-2867</a> <b>User story</b> · [UI] Governance Authority views participant's public key details in the UI · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10572/Epic-SIMPL-11873/Story-SIMPL-3996/README.md">SIMPL-3996</a> <b>User story</b> · [API] Governance Authority retrieves credential validity status of a participant · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10572/Epic-SIMPL-11873/Story-SIMPL-10509/README.md">SIMPL-10509</a> <b>User story</b> · [API] [IMPROVEMENT] Governance Authority retrieves credential status · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10572/Epic-SIMPL-11873/Story-SIMPL-14408/README.md">SIMPL-14408</a> <b>User story</b> · [API] Dataspace Governance Authority retrieves the list of dataspace participants · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10572/Epic-SIMPL-11873/Story-SIMPL-14411/README.md">SIMPL-14411</a> <b>User story</b> · [API] Dataspace Governance Authority agent creates a participant · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10572/Epic-SIMPL-11873/Story-SIMPL-14420/README.md">SIMPL-14420</a> <b>User story</b> · [API] Dataspace Governance Authority retrieves participant's details · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10572/Epic-SIMPL-11873/Story-SIMPL-14421/README.md">SIMPL-14421</a> <b>User story</b> · [API] Dataspace Governance Authority retrieves a participant certificate signing request · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10572/Epic-SIMPL-11873/Story-SIMPL-14429/README.md">SIMPL-14429</a> <b>User story</b> · [API] Dataspace Governance Authority retrieves the credentials of a participant · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10572/Epic-SIMPL-11873/Story-SIMPL-14441/README.md">SIMPL-14441</a> <b>User story</b> · [API] Dataspace Governance Authority retrieves a credential by its identifier · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10572/Epic-SIMPL-11873/Story-SIMPL-14531/README.md">SIMPL-14531</a> <b>User story</b> · [UI][REFACTOR] Dataspace Governance Authority viewing the onboarded participants list · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10572/Epic-SIMPL-11873/Story-SIMPL-14542/README.md">SIMPL-14542</a> <b>User story</b> · [UI][REFACTOR] Dataspace Governance Authority ordering the onboarded participants list · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10572/Epic-SIMPL-11873/Story-SIMPL-14544/README.md">SIMPL-14544</a> <b>User story</b> · [UI][REFACTOR] Dataspace Governance Authority filters the onboarded participants list · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10572/Epic-SIMPL-11873/Story-SIMPL-14557/README.md">SIMPL-14557</a> <b>User story</b> · [UI][REFACTOR] Dataspace Governance Authority views participant details from the list · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10572/Epic-SIMPL-11873/Story-SIMPL-14579/README.md">SIMPL-14579</a> <b>User story</b> · [UI] Dataspace Governance Authority filters participant credentials · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10572/Epic-SIMPL-11873/Story-SIMPL-14580/README.md">SIMPL-14580</a> <b>User story</b> · [UI] Dataspace Governance Authority sorts participant credentials · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10572/Epic-SIMPL-11873/Story-SIMPL-14581/README.md">SIMPL-14581</a> <b>User story</b> · [UI] Dataspace Governance Authority views participant credential renewal request · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10572/Epic-SIMPL-11873/Story-SIMPL-14989/README.md">SIMPL-14989</a> <b>User story</b> · [UI] Dataspace Governance Authority manages participant active credential from participant details page · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10572/Epic-SIMPL-11873/Story-SIMPL-15701/README.md">SIMPL-15701</a> <b>User story</b> · [API] Dataspace Governance Authority and Applicant users retrieves participant's details · <i>Developed</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-1292/L2-SIMPL-10572/Epic-SIMPL-11896/README.md">SIMPL-11896</a> <b>Epic</b> · Dataspace Governance Authority - Setting up auto renewal policy for credentials</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10572/Epic-SIMPL-11896/Story-SIMPL-17687/README.md">SIMPL-17687</a> <b>User story</b> · [API] Dataspace Governance Authority user retrieves the default automatic renewal configuration · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10572/Epic-SIMPL-11896/Story-SIMPL-17688/README.md">SIMPL-17688</a> <b>User story</b> · [API] Dataspace Participant agent creates the default automatic renewal configuration · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10572/Epic-SIMPL-11896/Story-SIMPL-17689/README.md">SIMPL-17689</a> <b>User story</b> · [API] Dataspace Governance Authority user updates the default automatic renewal configuration · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10572/Epic-SIMPL-11896/Story-SIMPL-17690/README.md">SIMPL-17690</a> <b>User story</b> · [API] Dataspace Participant agent deletes the default automatic renewal configuration · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10572/Epic-SIMPL-11896/Story-SIMPL-17702/README.md">SIMPL-17702</a> <b>User story</b> · [API] Dataspace Governance Authority user retrieves a participant's automatic renewal configuration · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10572/Epic-SIMPL-11896/Story-SIMPL-17705/README.md">SIMPL-17705</a> <b>User story</b> · [API] Dataspace Governance Authority user creates a participant's automatic renewal configuration · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10572/Epic-SIMPL-11896/Story-SIMPL-17707/README.md">SIMPL-17707</a> <b>User story</b> · [API] Dataspace Governance Authority user updates a participant's automatic renewal configuration · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10572/Epic-SIMPL-11896/Story-SIMPL-17710/README.md">SIMPL-17710</a> <b>User story</b> · [API]  Dataspace Governance Authority user deletes a participant's automatic renewal configuration · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10572/Epic-SIMPL-11896/Story-SIMPL-18288/README.md">SIMPL-18288</a> <b>User story</b> · [UI] Dataspace Governance Authority user manages default automatic renewal configuration · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10572/Epic-SIMPL-11896/Story-SIMPL-18291/README.md">SIMPL-18291</a> <b>User story</b> · [UI] Dataspace Governance Authority user manages participant-scoped automatic renewal configuration · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10572/Epic-SIMPL-11896/Story-SIMPL-18330/README.md">SIMPL-18330</a> <b>User story</b> · [API] Background service issuing renewed credentials · <i>Developed</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-1292/L2-SIMPL-10572/Epic-SIMPL-32437/README.md">SIMPL-32437</a> <b>Epic</b> · Dataspace Governance Authority - Credentials information on participants (Extension)</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10572/Epic-SIMPL-32437/Story-SIMPL-33856/README.md">SIMPL-33856</a> <b>User story</b> · [UI][IMPROVEMENT] Governance Authority lists ParticipantCredentials for each Participant · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10572/Epic-SIMPL-32437/Story-SIMPL-33857/README.md">SIMPL-33857</a> <b>User story</b> · [UI] Governance Authority views the details of a ParticipantCredentials for a Participant · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10572/Epic-SIMPL-32437/Story-SIMPL-33863/README.md">SIMPL-33863</a> <b>User story</b> · [API] Governance Authority lists ParticipantCredentials for each Participant · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10572/Epic-SIMPL-32437/Story-SIMPL-33864/README.md">SIMPL-33864</a> <b>User story</b> · [API] Governance Authority views the details of a ParticipantCredentials for a Participant · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10572/Epic-SIMPL-32437/Story-SIMPL-33865/README.md">SIMPL-33865</a> <b>User story</b> · [API] Governance Authority updates the status of a ParticipantCredentials for a Participant · <i>Developed</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-1292/L2-SIMPL-10572/Epic-SIMPL-32439/README.md">SIMPL-32439</a> <b>Epic</b> · Dataspace Governance Authority - Actions on participant's credentials (Extension)</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10572/Epic-SIMPL-32439/Story-SIMPL-33283/README.md">SIMPL-33283</a> <b>User story</b> · [API] Governance authority lists the bitstring status lists · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10572/Epic-SIMPL-32439/Story-SIMPL-33284/README.md">SIMPL-33284</a> <b>User story</b> · [API] Governance authority publish a bitstring status list · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10572/Epic-SIMPL-32439/Story-SIMPL-33285/README.md">SIMPL-33285</a> <b>User story</b> · [API] Governance authority update a bitstring status list · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-1292/L2-SIMPL-10594/README.md">SIMPL-10594</a> <b>L2</b> · Participant - Credential Renewal and Deployment</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-1292/L2-SIMPL-10594/Epic-SIMPL-2156/README.md">SIMPL-2156</a> <b>Epic</b> · Participant requests and installs new credentials</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10594/Epic-SIMPL-2156/Story-SIMPL-12335/README.md">SIMPL-12335</a> <b>User story</b> · [UI][IMPROVEMENT] Participant uploads and installs credentials · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10594/Epic-SIMPL-2156/Story-SIMPL-12357/README.md">SIMPL-12357</a> <b>User story</b> · [API] Dataspace Participant agent requests its credentials · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10594/Epic-SIMPL-2156/Story-SIMPL-12832/README.md">SIMPL-12832</a> <b>User story</b> · [API] Dataspace participant requests new credential issuance · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10594/Epic-SIMPL-2156/Story-SIMPL-12865/README.md">SIMPL-12865</a> <b>User story</b> · [UI] Participant requests new credential issuance from keypair detail page · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10594/Epic-SIMPL-2156/Story-SIMPL-13960/README.md">SIMPL-13960</a> <b>User story</b> · [API] Dataspace participant submits CSR to the Dataspace Governance Authority · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10594/Epic-SIMPL-2156/Story-SIMPL-14448/README.md">SIMPL-14448</a> <b>User story</b> · [API] Participant agent selects the new credential · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10594/Epic-SIMPL-2156/Story-SIMPL-14453/README.md">SIMPL-14453</a> <b>User story</b> · [API] Participant agent triggers a credential renewal process · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10594/Epic-SIMPL-2156/Story-SIMPL-14457/README.md">SIMPL-14457</a> <b>User story</b> · [API] Participant agent communicates a new certificate signing request (CSR) to Dataspace Governance Authority · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10594/Epic-SIMPL-2156/Story-SIMPL-15665/README.md">SIMPL-15665</a> <b>User story</b> · [UI] Participant installs a credential from the keypair detail view · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10594/Epic-SIMPL-2156/Story-SIMPL-17311/README.md">SIMPL-17311</a> <b>User story</b> · [API] Participant installs a credential · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10594/Epic-SIMPL-2156/Story-SIMPL-17646/README.md">SIMPL-17646</a> <b>User story</b> · [API] Participant user retrieves the active credential · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10594/Epic-SIMPL-2156/Story-SIMPL-17959/README.md">SIMPL-17959</a> <b>User story</b> · [UI][REFACTOR] Participant uploads and installs credentials · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10594/Epic-SIMPL-2156/Story-SIMPL-18334/README.md">SIMPL-18334</a> <b>User story</b> · [API] Participant agent background job syncs credentials and conditionally auto-installs based on automatic-renewal · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10594/Epic-SIMPL-2156/Story-SIMPL-18823/README.md">SIMPL-18823</a> <b>User story</b> · [API] Participant Tier 2 administrator retrieves the participant's automatic renewal configuration · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10594/Epic-SIMPL-2156/Story-SIMPL-18825/README.md">SIMPL-18825</a> <b>User story</b> · [API] Participant Tier 2 administrator sets the participant's automatic renewal configuration · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10594/Epic-SIMPL-2156/Story-SIMPL-18897/README.md">SIMPL-18897</a> <b>User story</b> · [UI] Participant configures automatic credential renewal in the agent settings page · <i>Developed</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-1292/L2-SIMPL-10594/Epic-SIMPL-2157/README.md">SIMPL-2157</a> <b>Epic</b> · Participant - Installed credentials status</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10594/Epic-SIMPL-2157/Story-SIMPL-10539/README.md">SIMPL-10539</a> <b>User story</b> · [API] Dataspace participant verify credentials · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10594/Epic-SIMPL-2157/Story-SIMPL-12869/README.md">SIMPL-12869</a> <b>User story</b> · [UI] Participant accessing the keypairs and credentials settings page · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10594/Epic-SIMPL-2157/Story-SIMPL-13084/README.md">SIMPL-13084</a> <b>User story</b> · [UI] Participant ordering the keypair list · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10594/Epic-SIMPL-2157/Story-SIMPL-13088/README.md">SIMPL-13088</a> <b>User story</b> · [UI] Participant agent filters the keypair list · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10594/Epic-SIMPL-2157/Story-SIMPL-13681/README.md">SIMPL-13681</a> <b>User story</b> · [API] Dataspace Participant agent retrieves the active keypair · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10594/Epic-SIMPL-2157/Story-SIMPL-13952/README.md">SIMPL-13952</a> <b>User story</b> · [API] Dataspace participant retrieves current keypair encryption algorithm · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10594/Epic-SIMPL-2157/Story-SIMPL-13953/README.md">SIMPL-13953</a> <b>User story</b> · [API] Dataspace participant checks for active keypair · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10594/Epic-SIMPL-2157/Story-SIMPL-13962/README.md">SIMPL-13962</a> <b>User story</b> · [API] Dataspace participant retrieves credentials associated with a keypair · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10594/Epic-SIMPL-2157/Story-SIMPL-14444/README.md">SIMPL-14444</a> <b>User story</b> · [API] Participant agent retrieves its own issued credentials · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10594/Epic-SIMPL-2157/Story-SIMPL-15655/README.md">SIMPL-15655</a> <b>User story</b> · [UI] Participant views keypair details from the list · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10594/Epic-SIMPL-2157/Story-SIMPL-15656/README.md">SIMPL-15656</a> <b>User story</b> · [UI] Participant sorts credentials bound to a keypair · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10594/Epic-SIMPL-2157/Story-SIMPL-15662/README.md">SIMPL-15662</a> <b>User story</b> · [UI] Participant filters credentials bound to a keypair · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10594/Epic-SIMPL-2157/Story-SIMPL-17522/README.md">SIMPL-17522</a> <b>User story</b> · [API] Dataspace Participant agent retrieves current agent participant details · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10594/Epic-SIMPL-2157/Story-SIMPL-17761/README.md">SIMPL-17761</a> <b>User story</b> · [UI][IMPROVEMENT] Participant views keypair details with credentialId column · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10594/Epic-SIMPL-2157/Story-SIMPL-17948/README.md">SIMPL-17948</a> <b>User story</b> · [UI][REFACTOR] Participant views keypair details from the list · <i>Developed</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-1292/L2-SIMPL-10594/Epic-SIMPL-32440/README.md">SIMPL-32440</a> <b>Epic</b> · Participant requests and installs new credentials (Extension)</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10594/Epic-SIMPL-32440/Story-SIMPL-33927/README.md">SIMPL-33927</a> <b>User story</b> · [API] Participant issues a verifiable presentation (Auth provider GET /tier1/v2/verifiablePresentation) · <i>Developed</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-1292/L2-SIMPL-10594/Epic-SIMPL-32441/README.md">SIMPL-32441</a> <b>Epic</b> · Participant - Installed credentials status (Extension)</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10594/Epic-SIMPL-32441/Story-SIMPL-33858/README.md">SIMPL-33858</a> <b>User story</b> · [API] Participant refresh a ParticipantCredential · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10594/Epic-SIMPL-32441/Story-SIMPL-33859/README.md">SIMPL-33859</a> <b>User story</b> · [UI][IMPROVEMENT] Participant lists ParticipantCredentials · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10594/Epic-SIMPL-32441/Story-SIMPL-33860/README.md">SIMPL-33860</a> <b>User story</b> · [UI]Participant views details of a ParticipantCredentials · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10594/Epic-SIMPL-32441/Story-SIMPL-33861/README.md">SIMPL-33861</a> <b>User story</b> · [API] Participant lists ParticipantCredentials · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-10594/Epic-SIMPL-32441/Story-SIMPL-33862/README.md">SIMPL-33862</a> <b>User story</b> · [API] Participant views details of a ParticipantCredential · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-1292/L2-SIMPL-12197/README.md">SIMPL-12197</a> <b>L2</b> · Governance Authority - Identity attributes assignment to participants</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-1292/L2-SIMPL-12197/Epic-SIMPL-10590/README.md">SIMPL-10590</a> <b>Epic</b> · Governance Authority assigns identity attributes to participants</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-12197/Epic-SIMPL-10590/Story-SIMPL-897/README.md">SIMPL-897</a> <b>User story</b> · Management API for assigning Identity Attributes to onboarded participants · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-12197/Epic-SIMPL-10590/Story-SIMPL-3237/README.md">SIMPL-3237</a> <b>User story</b> · [UI] Participant detail page - identity attributes · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-12197/Epic-SIMPL-10590/Story-SIMPL-3238/README.md">SIMPL-3238</a> <b>User story</b> · [UI] Participant detail page - identity attributes ordering · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-12197/Epic-SIMPL-10590/Story-SIMPL-3239/README.md">SIMPL-3239</a> <b>User story</b> · [UI] Participant detail page - identity attributes - filtering · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-12197/Epic-SIMPL-10590/Story-SIMPL-3904/README.md">SIMPL-3904</a> <b>User story</b> · [UI] Participant detail page - Remove attributes · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-1292/L2-SIMPL-12197/Epic-SIMPL-10590/Story-SIMPL-3905/README.md">SIMPL-3905</a> <b>User story</b> · [UI] Participant detail page - Assign attributes · <i>Developed</i></div>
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
