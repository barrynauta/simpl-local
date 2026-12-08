<!--
key: SIMPL-4741
type: Story
summary: Add Infrastructure Metrics to the Agent Usage Monitoring dashboard
status: Ready for DG Acceptance
priority: Medium
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-10742]
created: 2024-09-16
updated: 2026-12-01
-->

# SIMPL-4741 - Add Infrastructure Metrics to the Agent Usage Monitoring dashboard

> **Trace:** [BP12B · SIMPL-10777](../../../../README.md) (L0) › [SIMPL-2918](../../../README.md) (L1) › [SIMPL-2916](../../README.md) (L2) › [SIMPL-10742](../README.md) (Epic) › SIMPL-4741 (Story)
>
> **Story** · 🟢 **Developed**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

As an IT Admin for a Simpl-Open agent

I want to monitor infrastructure metrics related to the agent's usage

so that I can remain informed about the usage of the agent's infrastructure and, if required, troubleshoot issues.

+**Technical Description**+

Enrich the Agent Usage Monitoring Dashboard with panels that display the infrastructure metrics ingested in \[REDACTED\].

Panels proposal is listed below:

- CPU Usage as Pct of the Total Node CPU \[Metricbeat Kubernetes\]
- CPU Usage as Pct of the Defined Pod Limit \[Metricbeat Kubernetes\]
- Memory Usage as Pct of the Total Node Memory \[Metricbeat Kubernetes\]
- Memory Usage as Pct of the Defined Pod Limit \[Metricbeat Kubernetes\]
- Pods volumes used

+**Acceptance Criteria**+

- Agent Usage Monitoring Dashboard shows infrastructure metrics.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-10742 - A Participant uses pre-configured dashboards for monitoring](../README.md) (Epic)

