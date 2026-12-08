<!--
key: SIMPL-4646
type: Story
summary: Create an Agent Usage Monitoring dashboard presenting system logs
status: Ready for DG Acceptance
priority: Medium
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-10742]
created: 2024-09-13
updated: 2026-12-01
-->

# SIMPL-4646 - Create an Agent Usage Monitoring dashboard presenting system logs

> **Trace:** [BP12B · SIMPL-10777](../../../../README.md) (L0) › [SIMPL-2918](../../../README.md) (L1) › [SIMPL-2916](../../README.md) (L2) › [SIMPL-10742](../README.md) (Epic) › SIMPL-4646 (Story)
>
> **Story** · 🟢 **Developed**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

As an IT Admin of a Simpl-Open agent

I want to have a dashboard through with I can monitor Simpl-Open system (infrastructure technical) logs

so that I can easily detect and troubleshoot issues on the Simpl-Open agent.

+**Technical Description**+

Create a dashboard in Kibana called "Agent Usage Monitoring Dashboard ".

The dashboard should contain a Log Stream panel that display live streaming of the syslog index.

Generate a system log from one of the monitored components and confirm that it appears in the dashboard.

+**Acceptance Criteria**+

- Agent Usage Monitoring Dashboard exist in Kibana.
- The dashboard shows a live stream of the syslog index.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-10742 - A Participant uses pre-configured dashboards for monitoring](../README.md) (Epic)

