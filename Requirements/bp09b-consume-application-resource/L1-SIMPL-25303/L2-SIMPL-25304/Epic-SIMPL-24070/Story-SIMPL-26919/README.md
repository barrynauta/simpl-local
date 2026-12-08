<!--
key: SIMPL-26919
type: Story
summary: "[Backend][Update] Receiving email with SSH Key documentation"
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
components: [Infrastructure Management]
release: [Major Release Q2-2026]
parents: [SIMPL-24070]
created: 2026-04-25
updated: 2026-12-01
-->

# SIMPL-26919 - [Backend][Update] Receiving email with SSH Key documentation

> **Trace:** [BP09B · SIMPL-10773](../../../../README.md) (L0) › [SIMPL-25303](../../../README.md) (L1) › [SIMPL-25304](../../README.md) (L2) › [SIMPL-24070](../README.md) (Epic) › SIMPL-26919 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As an** Infrastructure Provider, **I want to** ensure that the automated provisioning success email sent to the Consumer includes a direct link to the necessary installation and SSH documentation, **so that** the Consumer can independently and securely install and configure Applications that fall under the scope of Simpl-Open on the provisioned VMs.

###### **Acceptance Criteria – Positive Scenarios****AC1 – Automated link inclusion in success notification**

- **Given** a provisioning request has successfully completed
- **When** the system triggers the automated "Provisioning Success" email to the Consumer
- **Then** the email must contain a clear, actionable link to the "Post-Provisioning & SSH Configuration" documentation.

**AC2 – Link Accuracy and Redirection**

- **Given** a Consumer receives the provisioning success email
- **When** the Consumer clicks the "Post-Provisioning & SSH Configuration" link
- **Then** they are redirected to the correct, up-to-date documentation guide regarding SSH key generation and application installation.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24070 - A consumer finalise the application deployment configuration](../README.md) (Epic)

