<!--
key: SIMPL-10238
type: Story
summary: System Administrator implement Alerting functionality for Elasticsearch Cluster
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
components: [Observability]
affected_release: [Major Release Q4-2025]
parents: [SIMPL-9471]
created: 2025-02-05
updated: 2026-12-01
-->

# SIMPL-10238 - System Administrator implement Alerting functionality for Elasticsearch Cluster

> **Trace:** [BP12B · SIMPL-10777](../../../../README.md) (L0) › [SIMPL-20061](../../../README.md) (L1) › [SIMPL-3180](../../README.md) (L2) › [SIMPL-9471](../README.md) (Epic) › SIMPL-10238 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**Description**

**As a** SIMPL System Administrator/DevOps Engineer

**I want** to receive notifications about alerts raised when performance issues occur on the monitoring system (ELK itself only)

**So that** I can ensure timely intervention and minimise downtime.

Scenario Outline: ELK Monitoring Alert conditions

Given I am a SIMPL System Administrator

When the \<metric> condition is met (\<condition>)

Then \<expected_outcome>

Examples:

| | | |
| --- | --- | --- |
| metric | condition | expected_outcome |
| Cluster Status | status is Yellow | an alert is raised and I receive a notification |
| Cluster Status | status is Red | an alert is raised and I receive a notification |
| Cluster Status | status is Green | no alert is raised |
| Node Availability | a node becomes unavailable | an alert is raised and I receive a notification |
| Node Availability | all nodes are available | no alert is raised |
| Disk Space Usage | usage exceeds the defined threshold (e.g., 85%) | an alert is raised and I receive a notification |
| Disk Space Usage | usage is less than or equal to the defined threshold (e.g., 85%) | no alert is raised |
| CPU Usage | CPU usage on any node remains consistently high (e.g., above 90% for the sustained period) | an alert is raised and I receive a notification |
| CPU Usage | CPU usage on any node remains consistently below (e.g., below or equal 90% for the sustained period) | no alert is raised |
| JVM Memory Pressure | memory pressure exceeds the defined heap limit | an alert is raised and I receive a notification |
| JVM Memory Pressure | memory pressure is less than or equal to the defined heap limit | no alert is raised |
| Indexing Rate | indexing rate is less than or equal to the defined threshold for the defined period | an alert is raised and I receive a notification |
| Indexing Rate | indexing rate exceeds the defined threshold for the defined period | no alert is raised |
| Search Rate | search rate is less than or equal to the defined threshold for the defined period | an alert is raised and I receive a notification |
| Search Rate | search rate exceeds the defined threshold for the defined period | no alert is raised |
| Shard Allocation | unassigned or relocating shards are present | an alert is raised and I receive a notification |
| Shard Allocation | all shards are assigned and stable | no alert is raised |

Each alert-rule with a condition, a schedule and the alerts indexes dedicated to information about the triggered action of the send alerts, documents structure in the alerts index.

**Documentation**

 \[REDACTED\]

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-9471 - A Participant creates and configures alerts](../README.md) (Epic)

