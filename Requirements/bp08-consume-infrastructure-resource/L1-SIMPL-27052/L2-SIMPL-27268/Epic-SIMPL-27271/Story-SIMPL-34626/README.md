<!--
key: SIMPL-34626
type: Story
summary: "[Credencial Link] Consumer receives provisioning notification email and retrieves credentials via secure single-resource portal link"
status: PBI Defined
priority: High
components: [Infrastructure Management]
release: [Major Release Q4-2026]
parents: [SIMPL-27271]
created: 2026-10-09
updated: 2026-12-03
-->

# SIMPL-34626 - [Credencial Link] Consumer receives provisioning notification email and retrieves credentials via secure single-resource portal link

> **Trace:** [BP08 · SIMPL-10771](../../../../README.md) (L0) › [SIMPL-27052](../../../README.md) (L1) › [SIMPL-27268](../../README.md) (L2) › [SIMPL-27271](../README.md) (Epic) › SIMPL-34626 (Story)
>
> **Story** · ⚪ **Planned**

<!-- field: description -->
## Description

**As a** Consumer,

**I want to** receive an automated notification email upon successful infrastructure resource provisioning containing connection instructions and a secure access link,

**so that** when I click the link and authenticate, I am routed directly to the single-resource credential page to retrieve my masked access secrets.

**Acceptance Criteria – Positive Scenarios**

AC1 – Receipt of Localized Provisioning Email

- Given an infrastructure offer requested by me has been successfully provisioned
- When the system dispatches the notification email generated from the resource's Output Template
- Then I receive an email containing resource context, connection metadata instructions, and a dynamic, secure credential link (secretAccessUrl)

AC2 – Deep-Link Authentication Intercept & Direct Routing

- Given I receive the resource access notification email
- When I click the secure credential URL link in the email
- Then the Consumer Agent application opens
- And if I am not currently logged in, the system presents the Login view while preserving my target link context
- And upon successful authentication, the application routes me directly to the dedicated single-resource credential page for that specific resource (bypassing manual dashboard navigation).

AC3 – Single-Resource Credential Inspection & Action

- Given I have landed on the single-resource credential page via the secure access link
- When the page renders
- Then I see my connection secrets display in a masked state (••••••••) by default
- And I can toggle the "Eye" icon to reveal cleartext credentials or click the "Copy to Clipboard" button to copy secrets to my system clipboard

**Acceptance Criteria – Negative Scenarios**

AC4 – Expired Token Link Redirection

- Given I receive a provisioning notification email with a secret access URL
- When I click the link after its expiration time-to-live window (24 hours)
- Then the Consumer Agent application opens
- and if I am not currently logged in, the system presents the Login view while preserving my target link context
- And upon successful authentication, renders a standalone error page stating: "This credential access link has expired. Please request a new access link."
- And prevents any exposure of underlying resource secrets or credentials.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-27271 - A Provider generates and sends an output message with access details to the Consumer](../README.md) (Epic)

