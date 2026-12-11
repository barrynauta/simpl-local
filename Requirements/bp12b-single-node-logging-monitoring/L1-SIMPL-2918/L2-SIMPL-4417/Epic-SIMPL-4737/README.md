<!--
key: SIMPL-4737
type: Epic
summary: A Participant deploys pre-configured dashboards for monitoring
status: Internal QA check
priority: Medium
epic_name: A Participant deploys pre-configured dashboards for monitoring
requirement_type: [Functional]
release: [Major Release Q2-2025]
parents: [SIMPL-4417]
children: [SIMPL-4729, SIMPL-4736, SIMPL-4738, SIMPL-5840]
created: 2024-09-16
updated: 2026-12-01
-->

# SIMPL-4737 - A Participant deploys pre-configured dashboards for monitoring

> **Trace:** [BP12B · SIMPL-10777](../../../README.md) (L0) › [SIMPL-2918](../../README.md) (L1) › [SIMPL-4417](../README.md) (L2) › SIMPL-4737 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Participant deploys pre-configured dashboards for monitoring**

<!-- field: description -->
## Description

**Storycard:**

**As** a Simpl-Open Participant,

**I want to** automatically deploy the pre-configured dashboards for monitoring during the deployment of my Simpl-Open agent,

**so that** the pre-configured dashboards are available within my agent without manual configuration.

**Acceptance Criteria:**

**Given** I am an IT administrator responsible to deploy the local agent for a Participant,

**and** the configuration files with the code of pre-configured dashboards are available in the GitLab repository,

**When** I initiate the automated deployment of the Simpl-Open agent,

**Then** the pre-configured dashboards are automatically deployed using the configuration files delivered with the Simpl-Open agent,

**and** I can immediately access and use the pre-configured dashboards for monitoring.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-4417 - A Participant deploys pre-configured dashboards for monitoring](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-4729 - Create a business monitoring dashboard in Kibana](Story-SIMPL-4729/README.md) (Story)
- 🔗 [SIMPL-4736 - Save the business monitoring dashboard as code](Story-SIMPL-4736/README.md) (Story)
- 🔗 [SIMPL-4738 - Deploy automatically the business monitoring dashboard](Story-SIMPL-4738/README.md) (Story)
- 🔗 [SIMPL-5840 - Adjust business monitoring dashboard based on user feedback](Story-SIMPL-5840/README.md) (Story)

