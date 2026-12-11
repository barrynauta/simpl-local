<!--
key: SIMPL-4729
type: Story
summary: Create a business monitoring dashboard in Kibana
status: Ready for DG Acceptance
priority: Medium
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-4737]
created: 2024-09-16
updated: 2026-12-01
-->

# SIMPL-4729 - Create a business monitoring dashboard in Kibana

> **Trace:** [BP12B · SIMPL-10777](../../../../README.md) (L0) › [SIMPL-2918](../../../README.md) (L1) › [SIMPL-4417](../../README.md) (L2) › [SIMPL-4737](../README.md) (Epic) › SIMPL-4729 (Story)
>
> **Story** · 🟢 **Developed**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

As a Business Administrator of a Simpl-Open agent

I want to monitor business logs (actions) through a dashboard

so that I can continuously have a view on the business actions within my agent and detect abnormal activity

+**Technical Description**+

Business logs are defined here: -\[REDACTED\]-

\[REDACTED\]

Create a dashboard in Kibana called "Business Monitoring Dashboard".

The dashboard should contain a Log Stream panel that display live streaming of the business logs index.

Load a sample business log in Elastic and confirm that it appears in the dashboard.

+**Acceptance Criteria**+

- Business Monitoring Dashboard exist in Kibana.
- The dashboard shows a live stream of the business logs index.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-4737 - A Participant deploys pre-configured dashboards for monitoring](../README.md) (Epic)

