<!--
key: SIMPL-31477
type: Story
summary: "[UI][integration]Provider manually inputs credential on Provisioned Resources to generate and send an email output template with a credential link"
status: PBI INTERNAL QA
priority: High
components: [Infrastructure Management]
release: [Major Release Q4-2026]
affected_release: [Major Release Q4-2026]
parents: [SIMPL-27269]
created: 2026-08-11
updated: 2026-12-03
-->

# SIMPL-31477 - [UI][integration]Provider manually inputs credential on Provisioned Resources to generate and send an email output template with a credential link

> **Trace:** [BP08 · SIMPL-10771](../../../../README.md) (L0) › [SIMPL-27052](../../../README.md) (L1) › [SIMPL-27268](../../README.md) (L2) › [SIMPL-27269](../README.md) (Epic) › SIMPL-31477 (Story)
>
> **Story** · 🟡 **In development**

<!-- field: description -->
## Description

**As an** Infrastructure Provider,

**I want to** manually enter credential details into the Output Template for a Provisioned Resource that waits for manual intervention,

**so that** I can generate a secure, dynamic credential link and send an email with access instructions to the Consumer for manual deployments.

###### **Acceptance Criteria – Positive Scenarios****AC1 – Manual Input & Credential Link Generation**

- **Given** I am an authenticated Infrastructure Provider with the INFRA_ADMIN role and management permissions on the Provisioned Resources dashboard
- **And** a resource entry has a status requiring manual intervention ("Awaiting Provisioning Input")
- **When** I open the row action menu and select **"Fill output message"**
- **And** I click **"Generate Link"** in the Output Template
- **And** I fill the required input and I click **"Generate"**
- **and** copy the link into the Output Template
- **Then** the system binds the secure credential access URL to the Output Template
- **And** the resource entry status is updated to "Ready to Send" And the UI displays a success notification banner

**AC2 – Manual send Output template with Generated Link**

- **Given** I am an authenticated Infrastructure Provider  with management permissions with the role INFRA_ADMIN on the Provisioned Resources dashboard
- **And** a resource entry has a status requiring manual intervention  ( ready to send)
- **When** I open the row action menu and select ”**Send Email**”
- **Then** the system dispatches the correspondent output template notification containing the credential link to the Consumer
- **And** updates the resource entry status to Activated, and displays a success notification banner

###### **Acceptance Criteria – Negative Scenarios****AC3 – Form Submission Blocked on Missing Mandatory Credential Fields**

- **Given** I am an authenticated Infrastructure Provider  with management permissions with the role INFRA_ADMIN on the Provisioned Resources dashboard
- **And**  I am on the manual credential input form for a Provisioned Resource
- **When** I attempt to click **"Generate"** while leaving mandatory parameters empty
- **Then** the UI blocks link creation
- **And** highlights the empty inputs with explicit validation messages (e.g., *"This credential field is required to generate the access link."*).

**AC4 – Cancellation Without State Persistence**

- **Given** I am an authenticated Infrastructure Provider  with management permissions with the role INFRA_ADMIN on the Provisioned Resources dashboard
- **And**  I am filling in credential parameters in the Output Template modal
- **When** I click **"Cancel"**
- **Then** the form closes cleanly without generating or dispatching a credential link
- **And** the resource remains in the Awaiting provisioning input state with no partial credential data persisted.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-27269 - A Provider creates and sends an output message with access details to the Consumer](../README.md) (Epic)

