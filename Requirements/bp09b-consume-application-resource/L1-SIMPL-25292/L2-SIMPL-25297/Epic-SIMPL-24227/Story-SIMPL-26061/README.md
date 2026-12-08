<!--
key: SIMPL-26061
type: Story
summary: Provider Notification for Application Consumption
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
parents: [SIMPL-24227]
created: 2026-04-07
updated: 2026-12-01
-->

# SIMPL-26061 - Provider Notification for Application Consumption

> **Trace:** [BP09B · SIMPL-10773](../../../../README.md) (L0) › [SIMPL-25292](../../../README.md) (L1) › [SIMPL-25297](../../README.md) (L2) › [SIMPL-24227](../README.md) (Epic) › SIMPL-26061 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As an Application** Provider

**I want to** receive a notification when a Consumer submits an application consumption request for an application resource that isn't linked to a workflow

**so that** I can manually share access to the requested application, aligned with its published resource description.

**Acceptance Criteria**

**AC1. Provider receives an e-mail notification when no workflow is associated**

**Given** an application resource description published in the Catalogue

**And** the application resource has no workflow associated

**When** a Consumer submits a request to consume the application

**Then** I receive a notification via email

**And** the notification includes all the information needed to handle the request (resource title, consumption details and Consumer's email)

**AC2 – Error message in case of email delivery failure**

**Given** an application resource description published in the Catalogue

**And** the application resource has no workflow associated

**When** a Consumer submits a request to consume the application

**And** the Provider notification email fails to be delivered

**Then** the consumption flow fails

**And** an error message is returned

**Goal**

Enable the **Asset Orchestrator** to notify an **Application Provider** when a Consumer submits a consumption request for an application resource **that has no workflow associated**, so the Provider can manually grant access to the application.

**Technical Description**

- When the Asset Orchestrator receives a request to execute an **application workflow** for a given `RESOURCE_ID`:
  - It checks whether the Application Resource has a workflow associated.
- If **no workflow is associated**:
  - The Asset Orchestrator **does not trigger any workflow execution**
  - The Asset Orchestrator sends a **notification email** to the Provider
- The Provider email address is retrieved from the Application Resource Description stored in the Asset Orchestrator and received from SD Tool during publication phase.

###### Notification content

The notification sent to the Provider must include:

- Application resource title
- Resource identifier
- Consumer's email
- Timestamp of the consumption request
- Any additional metadata required to grant access manually\

**Acceptance Criteria**

- The Asset Orchestrator detects when an application consumption request targets a resource without an associated workflow.
- No workflow execution is attempted for such requests.
- A notification email is sent to the Provider using the email stored in the resource description.
- The notification contains sufficient information for the Provider to manually grant access to the Consumer.
- The behavior is limited to **Application Resources only** and does not affect Data workflows.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24227 - A Provider receives a consumption request](../README.md) (Epic)

