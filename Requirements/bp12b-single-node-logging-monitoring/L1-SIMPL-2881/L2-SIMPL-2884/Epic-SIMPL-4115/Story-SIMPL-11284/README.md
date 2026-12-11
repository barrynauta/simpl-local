<!--
key: SIMPL-11284
type: Story
summary: Consumer monitors infrastructure consumption of its data/infra provider
status: DevTeam PBI blocked
priority: High
impact_on: Technical
components: [Observability]
release: [Major Release Q2-2025]
affected_release: [Major Release Q2-2025]
parents: [SIMPL-4115]
created: 2025-03-17
updated: 2026-12-02
-->

# SIMPL-11284 - Consumer monitors infrastructure consumption of its data/infra provider

> **Trace:** [BP12B · SIMPL-10777](../../../../README.md) (L0) › [SIMPL-2881](../../../README.md) (L1) › [SIMPL-2884](../../README.md) (L2) › [SIMPL-4115](../README.md) (Epic) › SIMPL-11284 (Story)
>
> **Story** · 🟡 **In development** · Impact on: **Technical**

<!-- field: description -->
## Description

**As** a Consumer using infrastructure resource deployed by a provider

**I want** to retrieve metrics from the provider related to my usage of the infrastructure resource

**so that** I can follow up on my consumption and on the performance of the provided infrastructure.

**Technical info**

- Monitoring metrics required:
  - CPU usage
  - Memory usage
  - Disk usage
  - Compute time
  - Throughput
  - Response time
  - Availability

**Acceptance criteria**

1. **Given** the infrastructure consumption monitoring is enabled\
    **When** the Consumer uses infrastructure resources from its data/infra Provider\
    **Then** it should securely retrieve infrastructure metrics from the Provider, regardless of the underlying infrastructure platform\
    **And** store these metrics locally in the Consumer’s repository for reliable, consistent monitoring and analysis.
2. **Given** the infrastructure consumption monitoring is enabled\
    **And** the infrastructure metrics are stored locally in the platform-agnostic Consumer's repository\
    **When** the Consumer checks its monitoring dashboard\
    **Then** it should display up-to-date infrastructure metrics related to its data/infra Provider resources, regardless of the underlying infrastructure technology or provider, ensuring consistent, reliable, and secure monitoring.
3. **Given** the infrastructure consumption monitoring is enabled\
    **When** the Consumer tries to access infrastructure resources metrics not related to his own consumption on his monitoring dashboard\
    **Then** the metrics must be inaccessible or not displayed, ensuring strict access control and data isolation regardless of the infrastructure platform.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-4115 - A Consumer collects metrics when they consume infrastructure resources](../README.md) (Epic)

