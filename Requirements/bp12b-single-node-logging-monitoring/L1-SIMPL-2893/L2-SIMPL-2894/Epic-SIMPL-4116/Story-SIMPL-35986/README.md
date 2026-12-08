<!--
key: SIMPL-35986
type: Story
summary: Generation of metrics during a data transfer
status: PBI Defined
priority: Low
parents: [SIMPL-4116]
created: 2026-10-29
updated: 2026-12-03
-->

# SIMPL-35986 - Generation of metrics during a data transfer

> **Trace:** [BP12B · SIMPL-10777](../../../../README.md) (L0) › [SIMPL-2893](../../../README.md) (L1) › [SIMPL-2894](../../README.md) (L2) › [SIMPL-4116](../README.md) (Epic) › SIMPL-35986 (Story)
>
> **Story** · ⚪ **Planned**

<!-- field: description -->
## Description

**As a** Participant

**I want to** generate following metrics during a data transfer that I am involved in (as Provider or Consumer):

- simpl_data_transfer_started_total
- simpl_data_transfer_completed_total
- simpl_data_transfer_failed_total
- simpl_data_transfer_active
- simpl_data_transfer_duration_seconds
- simpl_data_transfer_bytes_total
- simpl_data_transfer_latency_seconds
- simpl_data_transfer_missed_packets_total
- simpl_data_transfer_object_size_bytes

**So that** the metrics can be captured and stored in the local audit repository of my Simpl-Open agent

##### Acceptance Criteria

**AC1 — Generate lifecycle metrics**

**Given** a Participant with an active usage contract for a data resource

**When** the Consumer initiates the data transfer

**Then** following lifecycle metrics are always produced during the transfer:

- simpl_data_transfer_started_total
- simpl_data_transfer_completed_total
- simpl_data_transfer_failed_total
- simpl_data_transfer_active
- simpl_data_transfer_duration_seconds

**And** made available to the logging & monitoring component of the Simpl-Open agent of the Participant

**AC2 — Generate data plane metrics**

**Given** a Participant with an active usage contract for a data resource

**When** the Consumer initiates the data transfer

**Then** following lifecycle metrics are produced for the S3 data transfer during the transfer:

- simpl_data_transfer_bytes_total
- simpl_data_transfer_latency_seconds
- simpl_data_transfer_object_size_bytes

**And** made available to the logging & monitoring component of the Simpl-Open agent of the Participant

##### Note

The component responsible for each measurement must produce it and expose it to the Logging & Monitoring component through the Simpl-Open integration endpoint. The data plane owner is responsible for measurements specific to its transfer method.

Data-plane metrics are emitted only when supported by the selected transfer method. It must not imply that a method provides measurements it cannot observe.

For the S3 data plane, provide a technical proof of concept that exercises a representative transfer and demonstrates that supported data-plane measurements are emitted and available through the integration endpoint. Document the metrics demonstrated, any limitations, and how the measurements map to the integration contract.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-4116 - A Consumer collects metrics when data resources are transferred through their agent](../README.md) (Epic)

