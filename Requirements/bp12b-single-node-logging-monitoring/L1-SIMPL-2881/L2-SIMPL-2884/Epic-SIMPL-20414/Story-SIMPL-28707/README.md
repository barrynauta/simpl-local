<!--
key: SIMPL-28707
type: Story
summary: "Provider’s agent ingests the metrics related to the Consumer consumption of the infrastructure resources"
status: DevTeam PBI is ready for Implementation check
priority: Critical
to_integrate: "Yes"
components: [Infrastructure Management]
release: [Minor Release Q3-2026]
affected_release: [Major Release Q2-2026]
parents: [SIMPL-20414]
created: 2026-06-10
updated: 2026-12-01
-->

# SIMPL-28707 - Provider’s agent ingests the metrics related to the Consumer consumption of the infrastructure resources

> **Trace:** [BP12B · SIMPL-10777](../../../../README.md) (L0) › [SIMPL-2881](../../../README.md) (L1) › [SIMPL-2884](../../README.md) (L2) › [SIMPL-20414](../README.md) (Epic) › SIMPL-28707 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As** an IT administrator

**I want to** ingest metrics related to the Consumer consumption of the infrastructure resources

**so that** a Provider can access, monitor and analyse consumption of their infrastructure resources and the usage of Simpl-Open agent for operational and billing purposes.

**Acceptance Criteria – Positive Scenarios**

**AC1 – Infrastructure consumption metrics are successfully collected by a Provider agent**

**Given** the infrastructure resources are provisioned by the Provider to a Consumer based on a specific usage contract,

**When** the Consumer uses the infrastructure resource,

**Then** Simpl-Open Provider agent successfully collects at least the following metrics from my consumed infrastructure resources:

- CPU usage
- Memory usage
- Disk usage
- Compute time
- Throughput
- Response time
- Availability

**and** the metrics are made available to the Provider via the monitoring interface or API.

**Acceptance Criteria – Negative Scenarios**

**AC2 - Metrics are not collected by a Provider agent from a Consumer agent**

**Given** the infrastructure resources are provisioned by the Provider to a Consumer,

**When** the Consumer uses the resources, but no usage metrics are generated,

**Then** the Provider agent does not receive consumption metrics,

**and** the usage metrics are not collected for a contract related to the consumed infrastructure resource,

**and** an infrastructure alert is logged indicating missing metrics,

**and** an infrastructure alert is triggered to the Provider and IT Administrator.

**AC3 - Metrics ingestion failure**

**Given** the Consumer’s infrastructure consumption metrics are generated,

**When** the transmission to the Provider agent fails (e.g. network failure, timeout),

**Then** the metrics are not ingested to the ELK stack,

**and** the monitoring agents retries transmission based on configured retry number,

**and** the ELK stack triggers a monitoring alert to the notification service.

**Technical Info**:

Infrastructure Consumption Metrics from OVH Provider

**Additional Notes**:

- Alert template in JSON file format that describe the export of a message, an alert rule TO BO provided by MON.
- The consumption metrics originate from the provisioned infrastructure. To enable integration with the Monitoring solution, these metrics **must be provided by the INFRA team** in a structured, standardised, and agreed format.
- This alert template is required to be completed for the configuration prepared by Infrastructure team.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-20414 - A Provider collects metrics when their infrastructure resources are consumed by a Consumer](../README.md) (Epic)

