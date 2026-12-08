<!--
key: SIMPL-24071
type: Epic
summary: A Consumer deploys the application
status: Defined
priority: Low
epic_name: A Consumer deploys the application
requirement_type: [Functional]
parents: [SIMPL-25306]
children: [SIMPL-26451, SIMPL-27845, SIMPL-28667, SIMPL-29370]
created: 2026-02-16
updated: 2026-12-01
-->

# SIMPL-24071 - A Consumer deploys the application

> **Trace:** [BP09B · SIMPL-10773](../../../README.md) (L0) › [SIMPL-25305](../../README.md) (L1) › [SIMPL-25306](../README.md) (L2) › SIMPL-24071 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Consumer deploys the application**

<!-- field: description -->
## Description

| | |
| --- | --- |
| **As an** | Application Consumer |
| **I want to** | deploy the shared application |
| **so that** | I can use it in my target runtime environment |

**AC1. Automated Deployment**

| | |
| --- | --- |
| **Given** | a finalised set of deployment instructions identifying a target runtime environment, |
| **when** | I initiate the deployment from the user interface, |
| **then** | the execution of the deployment playbook is triggered |
| **and** | the steps in the playbook are executed to perform the installation |

**AC2. Secure Credential Injection**

| | |
| --- | --- |
| **Given** | an application's deployment was triggered |
| **when** | the process requires access to the targeted runtime environment |
| **then** | the SSH key is injected and the process is able to access the targeted runtime environment |

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-25306 - A Consumer initiates the automated deployment execution](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-26451 - \[UI\]\[Integration\] UI–Backend Integration for Deployment Script “Type” Attribute](Story-SIMPL-26451/README.md) (Story)
- 🔗 [SIMPL-27845 - Consumer triggers application deployment in a designated runtime environment via SemaphoreUI](Story-SIMPL-27845/README.md) (Story)
- 🔗 [SIMPL-28667 - \[Backend\]\[Implementation\] Deployment Script Types Management](Story-SIMPL-28667/README.md) (Story)
- 🔗 [SIMPL-29370 - \[UI\]\[integration\] UI-Backend Integration for Deployment Script Type Management](Story-SIMPL-29370/README.md) (Story)

