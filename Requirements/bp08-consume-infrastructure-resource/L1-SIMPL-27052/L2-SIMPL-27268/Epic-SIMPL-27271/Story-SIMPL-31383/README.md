<!--
key: SIMPL-31383
type: Story
summary: Email notification is sent with secure credential access URL upon VM provisioning completion
status: PBI Defined
priority: High
components: [Infrastructure Management]
release: [Major Release Q4-2026]
affected_release: [Major Release Q4-2026]
parents: [SIMPL-27271]
created: 2026-08-10
updated: 2026-12-03
-->

# SIMPL-31383 - Email notification is sent with secure credential access URL upon VM provisioning completion

> **Trace:** [BP08 · SIMPL-10771](../../../../README.md) (L0) › [SIMPL-27052](../../../README.md) (L1) › [SIMPL-27268](../../README.md) (L2) › [SIMPL-27271](../README.md) (Epic) › SIMPL-31383 (Story)
>
> **Story** · ⚪ **Planned**

<!-- field: description -->
## Description

**As an** Infrastructure provider,

**I want to** ensure that consumers receive an automated email notification formatted according to the Output Template when the VM provisioning of its request completes,

**so that** the consumer can click a secure, temporary credential URL to access Virtual Machine's login credentials.

###### **Acceptance Criteria – Positive Scenarios****AC1 – Automated Email Generation and Template Rendering**

- **Given** a VM provisioning request has successfully completed
- **When** the backend provisioning pipeline resolves the output parameters
- **Then** the Infrastructure script manager generates an HTML email using the associated VM Output Template
- **And** dispatches an email to the registered user email address with populated connection metadata and a dynamic secret URL link.

**AC2 – Navigation via Secure Credential Access Link**

- **Given** the consumer received the VM provisioning completion email
- **When** the secure credential URL contained in the email is clicked
- **Then** the user is re-directed to the Consumer Agent web application
- **And** upon authentication, it is directed straight to the protected single-resource credential page displaying the VM's user masked password/SSH key details.

###### **Acceptance Criteria – Negative Scenarios****AC3 – Access via Expired Secret Link**

- **Given** the consumer received a credential access email
- **When** the  secret URL that has already passed its expiration window
- **Then** when is clicked it  routes directly to a dedicated error page
- **And** displays an explicit message: *"This credential access link has expired or is no longer valid. Please request a new access link from your Credentials dashboard."*
- **And** no sensitive VM credentials or system details are exposed.

**AC4 – Suppression on Provisioning Failure**

- **Given** a VM provisioning transaction is initiated
- **When** the provisioning process fails during execution
- **Then** the credential Output Template email is suppressed
- **And** an failed provisioning email notification is sent instead.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-27271 - A Provider generates and sends an output message with access details to the Consumer](../README.md) (Epic)

